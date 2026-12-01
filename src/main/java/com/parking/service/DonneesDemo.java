package com.parking.service;

import com.parking.dao.*;
import com.parking.modele.parking.Disponibilite;
import com.parking.modele.parking.Parking;
import com.parking.modele.parking.PlaceParking;
import com.parking.modele.parking.StatutValidation;
import com.parking.modele.parking.TypePlace;
import com.parking.modele.utilisateur.Loueur;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.securite.Hacheur;
import com.parking.securite.JwtService;
import com.parking.util.Conversion;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/**
 * Places de démonstration (celles des maquettes, à Valenciennes), créées au démarrage si la base ne contient
 * encore aucun parking (clé demo.donnees). Elles sont déjà validées : la recherche fonctionne tout de suite.
 * Le loueur de démonstration reçoit un mot de passe aléatoire : personne ne peut se connecter avec ce compte.
 */
public final class DonneesDemo {
    public static final String EMAIL_LOUEUR = "loueur.demo@gareo.fr";

    /** heureDebut = -1 : ouverte 24 h/24, 7 j/7 ; sinon ouverte du lundi au vendredi de heureDebut à heureFin. */
    private record PlaceDemo(String parking, String adresse, double latitude, double longitude,
                             String numero, TypePlace type, double tarif, int heureDebut, int heureFin) {
    }

    private static final List<PlaceDemo> PLACES = List.of(
            new PlaceDemo("Parking Gare", "Place de la Gare, 59300 Valenciennes", 50.3633, 3.5170, "B14", TypePlace.ELECTRIQUE, 2.50, -1, -1),
            new PlaceDemo("Garage rue Lomprez", "12 rue Lomprez, 59300 Valenciennes", 50.3602, 3.5128, "Place 3", TypePlace.STANDARD, 1.80, 8, 20),
            new PlaceDemo("Parking Centre", "Place d'Armes, 59300 Valenciennes", 50.3577, 3.5232, "C02", TypePlace.STANDARD, 2.00, -1, -1),
            new PlaceDemo("Hôtel de ville", "Place d'Armes, 59300 Valenciennes", 50.3584, 3.5246, "niveau -1", TypePlace.ELECTRIQUE, 2.40, -1, -1),
            new PlaceDemo("Zone d'activités Nord", "Zone d'activités Nord, 59300 Valenciennes", 50.3720, 3.5100, "C1", TypePlace.CAMION, 3.00, -1, -1));

    private DonneesDemo() {
    }

    /** Crée les places de démonstration si la table PARKING est vide. Renvoie vrai si elles ont été créées. */
    public static boolean creerSiVide() {
        ParkingDAO parkingDAO = new ParkingDAO();
        PlaceParkingDAO placeDAO = new PlaceParkingDAO();
        DisponibiliteDAO disponibiliteDAO = new DisponibiliteDAO();
        UtilisateurDAO utilisateurDAO = new UtilisateurDAO();

        return ConnexionBD.enTransaction(conn -> {
            if (parkingDAO.compter(conn) > 0) {
                return false;
            }
            Utilisateur existant = utilisateurDAO.trouverParEmail(conn, EMAIL_LOUEUR);
            Loueur loueur = new Loueur(0, "Démo", "Loueur", EMAIL_LOUEUR, Hacheur.hacher(JwtService.secretAleatoire()), null, null, 0.0);
            if (existant == null) {
                utilisateurDAO.creer(conn, loueur);
            } else {
                loueur.setIdUtilisateur(existant.getIdUtilisateur());
                utilisateurDAO.changerRole(conn, existant.getIdUtilisateur(), "LOUEUR");
            }
            // Les créneaux récurrents partent du lundi de la semaine en cours
            LocalDate lundi = Conversion.maintenant().toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

            for (PlaceDemo d : PLACES) {
                Parking parking = new Parking(0, d.parking(), d.adresse(), d.latitude(), d.longitude());
                parkingDAO.creer(conn, parking);
                PlaceParking place = new PlaceParking(0, d.numero(), d.type(), d.tarif(), true, parking, loueur);
                place.setStatutValidation(StatutValidation.VALIDEE);
                placeDAO.creer(conn, place);

                // Un créneau hebdomadaire par jour (24 h, ou heureDebut-heureFin du lundi au vendredi)
                boolean continu = d.heureDebut() < 0;
                for (int jour = 0; jour < (continu ? 7 : 5); jour++) {
                    LocalDate j = lundi.plusDays(jour);
                    LocalDateTime debut = continu ? j.atStartOfDay() : j.atTime(d.heureDebut(), 0);
                    LocalDateTime fin = continu ? debut.plusDays(1) : j.atTime(d.heureFin(), 0);
                    disponibiliteDAO.creer(conn, new Disponibilite(0, debut, fin, true, place));
                }
            }
            return true;
        });
    }
}
