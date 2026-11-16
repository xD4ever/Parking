package com.parking.service;

import com.parking.dao.*;
import com.parking.modele.parking.*;
import com.parking.modele.utilisateur.Loueur;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.util.Conversion;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Espace loueur : mise en location de places, créneaux, revenus (cahier des charges 2.3.2, séquence 2).
 * Responsable : Mohamed
 */
public class LoueurService {

    /** Résumé des revenus affiché dans l'espace loueur. */
    public record Revenus(long totalCentimes, long ceMoisCentimes, int reservationsAVenir, Map<String, Long> parMoisCentimes) {
    }

    private final ParkingDAO parkingDAO = new ParkingDAO();
    private final PlaceParkingDAO placeDAO = new PlaceParkingDAO();
    private final DisponibiliteDAO disponibiliteDAO = new DisponibiliteDAO();
    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final PaiementDAO paiementDAO = new PaiementDAO();

    /**
     * Crée une place dans un parking existant (idParking) ou dans un nouveau parking (nouveauParking).
     * La place est EN_VERIFICATION jusqu'à la validation par un administrateur.
     * Un conducteur qui publie sa première place devient LOUEUR.
     */
    public PlaceParking creerPlace(Utilisateur u, Integer idParking, Parking nouveauParking,
                                   String numero, TypePlace type, Double tarifEuros) {
        verifierPlace(numero, type, tarifEuros);
        if ((idParking == null) == (nouveauParking == null)) {
            throw ErreurMetier.invalide("PARKING_OBLIGATOIRE", "Indiquez soit parkingId, soit un nouveau parking");
        }
        if (nouveauParking != null) {
            verifierParking(nouveauParking);
        }

        return ConnexionBD.enTransaction(conn -> {
            Parking parking;
            if (idParking != null) {
                parking = parkingDAO.trouverParId(conn, idParking);
                if (parking == null) {
                    throw ErreurMetier.introuvable("PARKING_INTROUVABLE", "Parking introuvable");
                }
            } else {
                parking = nouveauParking;
                parkingDAO.creer(conn, parking);
            }

            if ("CONDUCTEUR".equals(u.getRole())) {
                utilisateurDAO.changerRole(conn, u.getIdUtilisateur(), "LOUEUR");
            }
            Loueur loueur = new Loueur();
            loueur.setIdUtilisateur(u.getIdUtilisateur());

            PlaceParking place = new PlaceParking(0, numero.trim(), type, tarifEuros, true, parking, loueur);
            place.setStatutValidation(StatutValidation.EN_VERIFICATION);
            placeDAO.creer(conn, place);
            return placeDAO.trouverParId(conn, place.getIdPlace());
        });
    }

    /** Modifie une place. Changer le type renvoie la place en vérification. */
    public PlaceParking modifierPlace(Utilisateur u, int idPlace, String numero, TypePlace type, Double tarifEuros, Boolean actif) {
        verifierPlace(numero, type, tarifEuros);
        return ConnexionBD.enTransaction(conn -> {
            PlaceParking place = maPlace(conn, u, idPlace);
            if (place.getTypePlace() != type) {
                place.setStatutValidation(StatutValidation.EN_VERIFICATION);
            }
            place.setNumero(numero.trim());
            place.setTypePlace(type);
            place.setTarifHoraire(tarifEuros);
            if (actif != null) {
                place.setActif(actif);
            }
            placeDAO.mettreAJour(conn, place);
            return placeDAO.trouverParId(conn, idPlace);
        });
    }

    public Disponibilite ajouterDisponibilite(Utilisateur u, int idPlace, LocalDateTime debut, LocalDateTime fin, boolean recurrente) {
        if (debut == null || fin == null || !fin.isAfter(debut)) {
            throw ErreurMetier.invalide("CRENEAU_INVALIDE", "La fin du créneau doit être après le début");
        }
        if (recurrente && Duration.between(debut, fin).toDays() >= 7) {
            throw ErreurMetier.invalide("CRENEAU_INVALIDE", "Un créneau récurrent (hebdomadaire) doit durer moins de 7 jours");
        }
        return ConnexionBD.enTransaction(conn -> {
            PlaceParking place = maPlace(conn, u, idPlace);
            Disponibilite d = new Disponibilite(0, debut, fin, recurrente, place);
            disponibiliteDAO.creer(conn, d);
            return d;
        });
    }

    public void supprimerDisponibilite(Utilisateur u, int idPlace, int idDisponibilite) {
        ConnexionBD.enTransaction(conn -> {
            maPlace(conn, u, idPlace);
            if (!disponibiliteDAO.supprimer(conn, idDisponibilite, idPlace)) {
                throw ErreurMetier.introuvable("DISPONIBILITE_INTROUVABLE", "Créneau introuvable");
            }
            return null;
        });
    }

    public List<PlaceParking> mesPlaces(Utilisateur u) {
        return ConnexionBD.avec(conn -> {
            List<PlaceParking> places = placeDAO.trouverParLoueur(conn, u.getIdUtilisateur());
            for (PlaceParking p : places) {
                p.setDisponibilites(disponibiliteDAO.trouverParPlace(conn, p.getIdPlace()));
            }
            return places;
        });
    }

    public List<Parking> mesParkings(Utilisateur u) {
        return ConnexionBD.avec(conn -> parkingDAO.trouverParLoueur(conn, u.getIdUtilisateur()));
    }

    public Revenus revenus(Utilisateur u) {
        return ConnexionBD.avec(conn -> {
            reservationDAO.marquerTerminees(conn);
            Utilisateur frais = utilisateurDAO.trouverParId(conn, u.getIdUtilisateur());
            double total = frais instanceof Loueur ? ((Loueur) frais).consulterRevenus() : 0.0;

            Map<String, Long> parMois = new LinkedHashMap<>();
            paiementDAO.revenusParMois(conn, u.getIdUtilisateur())
                    .forEach((mois, euros) -> parMois.put(mois, Conversion.versCentimes(euros)));
            String moisCourant = YearMonth.now(Conversion.fuseau()).toString();

            return new Revenus(Conversion.versCentimes(total),
                    parMois.getOrDefault(moisCourant, 0L),
                    reservationDAO.compterAVenirPourLoueur(conn, u.getIdUtilisateur()),
                    parMois);
        });
    }

    // --- Outils internes ---

    private PlaceParking maPlace(java.sql.Connection conn, Utilisateur u, int idPlace) throws java.sql.SQLException {
        PlaceParking place = placeDAO.trouverParId(conn, idPlace);
        if (place == null) {
            throw ErreurMetier.introuvable("PLACE_INTROUVABLE", "Place introuvable");
        }
        if (place.getLoueur().getIdUtilisateur() != u.getIdUtilisateur()) {
            throw ErreurMetier.interdit("Cette place ne vous appartient pas");
        }
        return place;
    }

    private static void verifierPlace(String numero, TypePlace type, Double tarif) {
        if (numero == null || numero.isBlank() || type == null || tarif == null) {
            throw ErreurMetier.invalide("CHAMP_OBLIGATOIRE", "Numéro, type de place et tarif sont obligatoires");
        }
        if (tarif < 0 || tarif > 1000) {
            throw ErreurMetier.invalide("TARIF_INVALIDE", "Le tarif horaire doit être compris entre 0 et 1000 €");
        }
    }

    private static void verifierParking(Parking p) {
        if (p.getNom() == null || p.getNom().isBlank() || p.getAdresse() == null || p.getAdresse().isBlank()) {
            throw ErreurMetier.invalide("CHAMP_OBLIGATOIRE", "Le nom et l'adresse du parking sont obligatoires");
        }
        if (p.getLatitude() < -90 || p.getLatitude() > 90 || p.getLongitude() < -180 || p.getLongitude() > 180) {
            throw ErreurMetier.invalide("POSITION_INVALIDE", "Latitude ou longitude invalide");
        }
    }
}
