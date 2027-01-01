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

import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/**
 * Parkings de démonstration (ceux des maquettes, à Valenciennes), avec plusieurs places chacun, créés au démarrage
 * si la base ne contient encore aucun parking (clé demo.donnees). Les places sont déjà validées : la recherche
 * fonctionne tout de suite. Le loueur de démonstration reçoit un mot de passe aléatoire : personne ne peut se
 * connecter avec ce compte.
 */
public final class DonneesDemo {
    public static final String EMAIL_LOUEUR = "loueur.demo@gareo.fr";

    /** heureDebut = -1 : ouverte 24 h/24, 7 j/7 ; sinon ouverte du lundi au vendredi de heureDebut à heureFin. */
    private record PlaceDemo(String parking, String adresse, double latitude, double longitude,
                             String numero, TypePlace type, double tarif, int heureDebut, int heureFin) {
    }

    private static final String GARE = "Parking Gare", GARE_ADR = "Place de la Gare, 59300 Valenciennes";
    private static final String LOMPREZ = "Garage rue Lomprez", LOMPREZ_ADR = "12 rue Lomprez, 59300 Valenciennes";
    private static final String CENTRE = "Parking Centre", CENTRE_ADR = "Place d'Armes, 59300 Valenciennes";
    private static final String MAIRIE = "Hôtel de ville", MAIRIE_ADR = "Place d'Armes, 59300 Valenciennes";
    private static final String NORD = "Zone d'activités Nord", NORD_ADR = "Zone d'activités Nord, 59300 Valenciennes";

    /** La première place de chaque parking est celle des maquettes ; les autres complètent le parking. */
    private static final List<PlaceDemo> PLACES = List.of(
            new PlaceDemo(GARE, GARE_ADR, 50.3633, 3.5170, "B14", TypePlace.ELECTRIQUE, 2.50, -1, -1),
            new PlaceDemo(GARE, GARE_ADR, 50.3633, 3.5170, "B10", TypePlace.STANDARD, 2.00, -1, -1),
            new PlaceDemo(GARE, GARE_ADR, 50.3633, 3.5170, "B11", TypePlace.STANDARD, 2.00, -1, -1),
            new PlaceDemo(GARE, GARE_ADR, 50.3633, 3.5170, "B12", TypePlace.STANDARD, 2.00, -1, -1),
            new PlaceDemo(GARE, GARE_ADR, 50.3633, 3.5170, "B15", TypePlace.ELECTRIQUE, 2.50, -1, -1),
            new PlaceDemo(LOMPREZ, LOMPREZ_ADR, 50.3602, 3.5128, "Place 3", TypePlace.STANDARD, 1.80, 8, 20),
            new PlaceDemo(LOMPREZ, LOMPREZ_ADR, 50.3602, 3.5128, "Place 1", TypePlace.STANDARD, 1.80, 8, 20),
            new PlaceDemo(LOMPREZ, LOMPREZ_ADR, 50.3602, 3.5128, "Place 2", TypePlace.STANDARD, 1.80, 8, 20),
            new PlaceDemo(CENTRE, CENTRE_ADR, 50.3577, 3.5232, "C02", TypePlace.STANDARD, 2.00, -1, -1),
            new PlaceDemo(CENTRE, CENTRE_ADR, 50.3577, 3.5232, "C01", TypePlace.STANDARD, 2.00, -1, -1),
            new PlaceDemo(CENTRE, CENTRE_ADR, 50.3577, 3.5232, "C03", TypePlace.STANDARD, 2.00, -1, -1),
            new PlaceDemo(CENTRE, CENTRE_ADR, 50.3577, 3.5232, "C04", TypePlace.STANDARD, 2.00, -1, -1),
            new PlaceDemo(CENTRE, CENTRE_ADR, 50.3577, 3.5232, "C05", TypePlace.ELECTRIQUE, 2.40, -1, -1),
            new PlaceDemo(CENTRE, CENTRE_ADR, 50.3577, 3.5232, "C06", TypePlace.ELECTRIQUE, 2.40, -1, -1),
            new PlaceDemo(MAIRIE, MAIRIE_ADR, 50.3584, 3.5246, "niveau -1", TypePlace.ELECTRIQUE, 2.40, -1, -1),
            new PlaceDemo(MAIRIE, MAIRIE_ADR, 50.3584, 3.5246, "A2", TypePlace.STANDARD, 2.20, -1, -1),
            new PlaceDemo(MAIRIE, MAIRIE_ADR, 50.3584, 3.5246, "A3", TypePlace.STANDARD, 2.20, -1, -1),
            new PlaceDemo(MAIRIE, MAIRIE_ADR, 50.3584, 3.5246, "A4", TypePlace.STANDARD, 2.20, -1, -1),
            new PlaceDemo(NORD, NORD_ADR, 50.3720, 3.5100, "C1", TypePlace.CAMION, 3.00, -1, -1),
            new PlaceDemo(NORD, NORD_ADR, 50.3720, 3.5100, "C2", TypePlace.CAMION, 3.00, -1, -1),
            new PlaceDemo(NORD, NORD_ADR, 50.3720, 3.5100, "C3", TypePlace.CAMION, 3.20, -1, -1));

    private DonneesDemo() {
    }

    /** Crée le loueur et les parkings de démonstration si la table PARKING est vide. Renvoie vrai si elles ont été créées. */
    public static boolean creerSiVide() {
        ParkingDAO parkingDAO = new ParkingDAO();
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
            ajouterManquantes(conn, loueur);
            return true;
        });
    }

    /**
     * Base créée avec une version précédente (une seule place par parking de démonstration) : ajoute les places
     * manquantes aux parkings du loueur de démonstration. Ne fait rien si ce loueur n'existe pas. Renvoie le nombre
     * de places ajoutées.
     */
    public static int completer() {
        UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
        return ConnexionBD.enTransaction(conn -> {
            Utilisateur existant = utilisateurDAO.trouverParEmail(conn, EMAIL_LOUEUR);
            if (existant == null) {
                return 0;
            }
            Loueur loueur = new Loueur();
            loueur.setIdUtilisateur(existant.getIdUtilisateur());
            return ajouterManquantes(conn, loueur);
        });
    }

    /** Crée chaque parking et chaque place de démonstration qui n'existe pas encore chez ce loueur. */
    private static int ajouterManquantes(Connection conn, Loueur loueur) throws SQLException {
        ParkingDAO parkingDAO = new ParkingDAO();
        PlaceParkingDAO placeDAO = new PlaceParkingDAO();
        DisponibiliteDAO disponibiliteDAO = new DisponibiliteDAO();
        // Les créneaux récurrents partent du lundi de la semaine en cours
        LocalDate lundi = Conversion.maintenant().toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        int ajoutees = 0;

        for (PlaceDemo d : PLACES) {
            Parking parking = null;
            for (Parking p : parkingDAO.trouverParLoueur(conn, loueur.getIdUtilisateur())) {
                if (p.getNom().equals(d.parking()) && p.getAdresse().equals(d.adresse())) {
                    parking = p;
                }
            }
            if (parking == null) {
                parking = new Parking(0, d.parking(), d.adresse(), d.latitude(), d.longitude());
                parkingDAO.creer(conn, parking);
            }
            int idParking = parking.getIdParking();
            if (placeDAO.trouverParParking(conn, idParking).stream().anyMatch(p -> p.getNumero().equals(d.numero()))) {
                continue;
            }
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
            ajoutees++;
        }
        return ajoutees;
    }
}
