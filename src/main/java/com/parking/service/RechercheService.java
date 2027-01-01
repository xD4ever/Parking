package com.parking.service;

import com.parking.dao.*;
import com.parking.modele.parking.Disponibilite;
import com.parking.modele.parking.Parking;
import com.parking.modele.parking.PlaceParking;
import com.parking.modele.parking.TypePlace;
import com.parking.modele.reservation.Reservation;
import com.parking.modele.utilisateur.TypeVehicule;
import com.parking.modele.utilisateur.Vehicule;
import com.parking.util.Conversion;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Recherche de places libres et compatibles (cahier des charges 2.3.3, séquence 3).
 * Responsable : Mohamed
 */
public class RechercheService {

    /** Une place trouvée, avec sa distance (null si aucune position fournie) et le prix du créneau. */
    public record Resultat(PlaceParking place, Integer distanceMetres, long prixTotalCentimes) {
    }

    /** Détail d'une place : ses créneaux d'ouverture et ses créneaux déjà pris. */
    public record DetailPlace(PlaceParking place, List<Disponibilite> disponibilites, List<Reservation> occupees) {
    }

    /**
     * Un parking trouvé : nombre de places libres et compatibles sur le créneau, et la place qui serait attribuée
     * en réservant dans ce parking (avec son prix).
     */
    public record ResultatParking(Parking parking, Integer distanceMetres, int placesLibres, PlaceParking placeAttribuee,
                                  long prixTotalCentimes, boolean rechargeDisponible) {
    }

    /** Une place d'un parking sur un créneau : libre (ouverte et pas réservée) et compatible avec le véhicule. */
    public record EtatPlace(PlaceParking place, boolean libre, boolean compatible) {
    }

    /** Les places d'un parking sur un créneau, et celle qui serait attribuée (null si aucune ne convient). */
    public record DisponibiliteParking(Parking parking, List<EtatPlace> places, PlaceParking placeAttribuee,
                                       long prixTotalCentimes, boolean rechargeDisponible) {
        public int placesLibres() {
            return (int) places.stream().filter(e -> e.libre() && e.compatible()).count();
        }
    }

    /**
     * Ordre d'attribution d'une place quand on réserve dans un parking sans choisir sa place :
     * une place avec borne pour une voiture électrique, puis la moins chère, puis par numéro.
     */
    public static Comparator<PlaceParking> ordreAttribution(TypeVehicule type) {
        Comparator<PlaceParking> borne = Comparator.comparingInt(
                p -> type == TypeVehicule.ELECTRIQUE && p.getTypePlace() == TypePlace.ELECTRIQUE ? 0 : 1);
        return borne.thenComparingDouble(PlaceParking::getTarifHoraire).thenComparing(PlaceParking::getNumero);
    }

    private final PlaceParkingDAO placeDAO = new PlaceParkingDAO();
    private final DisponibiliteDAO disponibiliteDAO = new DisponibiliteDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final ParkingDAO parkingDAO = new ParkingDAO();
    private final int minutesAttente;

    public RechercheService() {
        this(15);
    }

    public RechercheService(int minutesAttente) {
        this.minutesAttente = minutesAttente;
    }

    /**
     * Places libres sur [debut, debut + dureeHeures] :
     *  1. actives, validées et compatibles avec le véhicule (SQL) ;
     *  2. sans réservation active qui chevauche (SQL) ;
     *  3. ouvertes par le loueur sur tout le créneau (Java : créneaux récurrents) ;
     *  4. dans le rayon demandé autour de (lat, lng), triées par distance.
     */
    public List<Resultat> chercher(Double lat, Double lng, Double rayonKm, String zone,
                                   LocalDateTime debut, int dureeHeures, TypeVehicule typeVehicule) {
        if (debut == null || dureeHeures < 1) {
            throw ErreurMetier.invalide("PARAMETRE_INVALIDE", "debut et dureeHeures (>= 1) sont obligatoires");
        }
        if ((lat == null) != (lng == null)) {
            throw ErreurMetier.invalide("PARAMETRE_INVALIDE", "lat et lng doivent être fournis ensemble");
        }
        LocalDateTime fin = debut.plusHours(dureeHeures);
        List<TypePlace> types = typeVehicule == null ? List.of(TypePlace.values()) : Vehicule.typesCompatibles(typeVehicule);
        double rayon = rayonKm == null ? 5.0 : rayonKm;

        return ConnexionBD.avec(conn -> {
            reservationDAO.expirerAttentes(conn, minutesAttente);
            List<Resultat> resultats = new ArrayList<>();
            for (PlaceParking place : placeDAO.chercherLibres(conn, types, debut, fin)) {
                List<Disponibilite> dispos = disponibiliteDAO.trouverParPlace(conn, place.getIdPlace());
                if (!Disponibilite.couvrent(dispos, debut, fin)) {
                    continue;
                }
                if (!correspondZone(place.getParking(), zone)) {
                    continue;
                }
                Integer distance = null;
                if (lat != null) {
                    distance = (int) Math.round(distanceKm(lat, lng,
                            place.getParking().getLatitude(), place.getParking().getLongitude()) * 1000);
                    if (distance > rayon * 1000) {
                        continue;
                    }
                }
                long prix = Conversion.versCentimes(place.getTarifHoraire()) * dureeHeures;
                resultats.add(new Resultat(place, distance, prix));
            }
            if (lat != null) {
                resultats.sort(Comparator.comparing(Resultat::distanceMetres));
            } else {
                resultats.sort(Comparator.comparing(Resultat::prixTotalCentimes));
            }
            return resultats;
        });
    }

    /**
     * Parkings ayant au moins une place libre et compatible sur le créneau (mêmes critères que chercher),
     * triés par distance si une position est donnée, sinon par prix.
     */
    public List<ResultatParking> chercherParkings(Double lat, Double lng, Double rayonKm, String zone,
                                                  LocalDateTime debut, int dureeHeures, TypeVehicule typeVehicule) {
        Map<Integer, List<Resultat>> parParking = new LinkedHashMap<>();
        for (Resultat r : chercher(lat, lng, rayonKm, zone, debut, dureeHeures, typeVehicule)) {
            parParking.computeIfAbsent(r.place().getParking().getIdParking(), k -> new ArrayList<>()).add(r);
        }
        List<ResultatParking> res = new ArrayList<>();
        for (List<Resultat> groupe : parParking.values()) {
            PlaceParking attribuee = groupe.stream().map(Resultat::place).min(ordreAttribution(typeVehicule)).orElseThrow();
            boolean recharge = typeVehicule == TypeVehicule.ELECTRIQUE
                    && groupe.stream().anyMatch(r -> r.place().getTypePlace() == TypePlace.ELECTRIQUE);
            res.add(new ResultatParking(attribuee.getParking(), groupe.get(0).distanceMetres(), groupe.size(), attribuee,
                    Conversion.versCentimes(attribuee.getTarifHoraire()) * dureeHeures, recharge));
        }
        if (lat != null) {
            res.sort(Comparator.comparing(ResultatParking::distanceMetres));
        } else {
            res.sort(Comparator.comparingLong(ResultatParking::prixTotalCentimes));
        }
        return res;
    }

    /**
     * Toutes les places visibles d'un parking sur [debut, debut + dureeHeures] : libres ou non, compatibles ou non
     * avec le type de véhicule (toutes compatibles si typeVehicule est null), et la place qui serait attribuée.
     */
    public DisponibiliteParking disponibiliteParking(int idParking, LocalDateTime debut, int dureeHeures, TypeVehicule typeVehicule) {
        if (debut == null || dureeHeures < 1) {
            throw ErreurMetier.invalide("PARAMETRE_INVALIDE", "debut et dureeHeures (>= 1) sont obligatoires");
        }
        LocalDateTime fin = debut.plusHours(dureeHeures);
        List<TypePlace> compatibles = typeVehicule == null ? List.of(TypePlace.values()) : Vehicule.typesCompatibles(typeVehicule);
        return ConnexionBD.avec(conn -> {
            Parking parking = parkingDAO.trouverParId(conn, idParking);
            if (parking == null) {
                throw ErreurMetier.introuvable("PARKING_INTROUVABLE", "Parking introuvable");
            }
            reservationDAO.expirerAttentes(conn, minutesAttente);
            Set<Integer> sansReservation = new HashSet<>();
            for (PlaceParking p : placeDAO.chercherLibres(conn, List.of(TypePlace.values()), debut, fin)) {
                if (p.getParking().getIdParking() == idParking) {
                    sansReservation.add(p.getIdPlace());
                }
            }
            List<EtatPlace> places = new ArrayList<>();
            for (PlaceParking p : placeDAO.trouverParParking(conn, idParking)) {
                if (!p.estReservable()) {
                    continue;
                }
                boolean libre = sansReservation.contains(p.getIdPlace())
                        && Disponibilite.couvrent(disponibiliteDAO.trouverParPlace(conn, p.getIdPlace()), debut, fin);
                places.add(new EtatPlace(p, libre, compatibles.contains(p.getTypePlace())));
            }
            PlaceParking attribuee = places.stream().filter(e -> e.libre() && e.compatible()).map(EtatPlace::place)
                    .min(ordreAttribution(typeVehicule)).orElse(null);
            long prix = attribuee == null ? 0 : Conversion.versCentimes(attribuee.getTarifHoraire()) * dureeHeures;
            boolean recharge = typeVehicule == TypeVehicule.ELECTRIQUE && places.stream()
                    .anyMatch(e -> e.libre() && e.place().getTypePlace() == TypePlace.ELECTRIQUE);
            return new DisponibiliteParking(parking, places, attribuee, prix, recharge);
        });
    }

    public DetailPlace detailPlace(int idPlace) {
        return ConnexionBD.avec(conn -> {
            PlaceParking place = placeDAO.trouverParId(conn, idPlace);
            if (place == null) {
                throw ErreurMetier.introuvable("PLACE_INTROUVABLE", "Place introuvable");
            }
            reservationDAO.expirerAttentes(conn, minutesAttente);
            return new DetailPlace(place,
                    disponibiliteDAO.trouverParPlace(conn, idPlace),
                    reservationDAO.creneauxOccupes(conn, idPlace, Conversion.maintenant()));
        });
    }

    /** Un parking et ses places visibles par le public (validées et actives). */
    public Parking parking(int idParking) {
        return ConnexionBD.avec(conn -> {
            Parking parking = parkingDAO.trouverParId(conn, idParking);
            if (parking == null) {
                throw ErreurMetier.introuvable("PARKING_INTROUVABLE", "Parking introuvable");
            }
            for (PlaceParking p : placeDAO.trouverParParking(conn, idParking)) {
                if (p.estReservable()) {
                    parking.ajouterPlace(p);
                }
            }
            return parking;
        });
    }

    /**
     * Filtre texte : chaque mot de la zone (3 lettres ou plus, sans les accents ni la casse) doit apparaître
     * dans le nom ou l'adresse du parking. « Gare de Valenciennes » trouve « Parking Gare, Place de la Gare, Valenciennes ».
     */
    static boolean correspondZone(Parking parking, String zone) {
        if (zone == null || zone.isBlank()) {
            return true;
        }
        String cible = sansAccents(parking.getNom() + " " + parking.getAdresse());
        for (String mot : sansAccents(zone).split("[^a-z0-9]+")) {
            if (mot.length() >= 3 && !MOTS_IGNORES.contains(mot) && !cible.contains(mot)) {
                return false;
            }
        }
        return true;
    }

    private static final Set<String> MOTS_IGNORES = Set.of("les", "des", "aux", "sur", "pres");

    private static String sansAccents(String texte) {
        return Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
    }

    /** Distance à vol d'oiseau entre deux points GPS (formule de haversine). */
    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double rayonTerre = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return rayonTerre * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
