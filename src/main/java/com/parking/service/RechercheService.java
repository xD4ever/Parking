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
import java.util.List;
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
