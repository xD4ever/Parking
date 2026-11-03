package com.parking.service;

import com.parking.dao.*;
import com.parking.modele.parking.PlaceParking;
import com.parking.modele.reservation.Paiement;
import com.parking.modele.reservation.Reservation;
import com.parking.modele.reservation.StatutReservation;
import com.parking.modele.utilisateur.Loueur;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.modele.utilisateur.Vehicule;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;

// Responsable : Mohamed
public class ReservationService {
    private final ReservationDAO reservationDAO;
    private final PaiementDAO paiementDAO;
    private final UtilisateurDAO utilisateurDAO;
    private final PlaceParkingDAO placeParkingDAO;

    public ReservationService() {
        this.reservationDAO = new ReservationDAO();
        this.paiementDAO = new PaiementDAO();
        this.utilisateurDAO = new UtilisateurDAO();
        this.placeParkingDAO = new PlaceParkingDAO();
    }

    public ReservationService(ReservationDAO reservationDAO, PaiementDAO paiementDAO, UtilisateurDAO utilisateurDAO, PlaceParkingDAO placeParkingDAO) {
        this.reservationDAO = reservationDAO;
        this.paiementDAO = paiementDAO;
        this.utilisateurDAO = utilisateurDAO;
        this.placeParkingDAO = placeParkingDAO;
    }

    public Reservation reserver(Utilisateur conducteur, Vehicule vehicule, PlaceParking place, LocalDateTime debut, LocalDateTime fin, String modePaiement) {
        if (conducteur == null || vehicule == null || place == null || debut == null || fin == null || !fin.isAfter(debut)) {
            throw new IllegalArgumentException("Paramètres de réservation invalides");
        }

        if (!vehicule.estCompatible(place)) {
            throw new IllegalArgumentException("Le véhicule n'est pas compatible avec cette place de parking");
        }

        long heures = Duration.between(debut, fin).toHours();
        if (heures <= 0) {
            heures = 1;
        }
        double prixTotal = place.calculerPrix((int) heures);

        Reservation reservation = new Reservation(0, debut, fin, StatutReservation.EN_ATTENTE, prixTotal, conducteur, vehicule, place);

        // Gestion de la transaction et du contrôle de concurrence
        Connection conn = null;
        try {
            conn = ConnexionBD.getConnection();
            conn.setAutoCommit(false);

            // Vérifier s'il y a un conflit avec verrouillage pessimiste
            if (reservationDAO.existeChevauchement(place.getIdPlace(), debut, fin, conn)) {
                conn.rollback();
                throw new IllegalStateException("La place est déjà réservée pour ce créneau horaire");
            }

            // Créer la réservation au statut EN_ATTENTE
            if (!reservationDAO.creer(reservation, conn)) {
                conn.rollback();
                return null;
            }

            // Effectuer le paiement
            Paiement paiement = new Paiement(0, prixTotal, LocalDateTime.now(), modePaiement != null ? modePaiement : "CARTE_BANCAIRE", reservation);
            if (!paiement.effectuer() || !paiementDAO.creer(paiement, conn)) {
                conn.rollback();
                throw new IllegalStateException("Échec du paiement");
            }

            // Confirmer la réservation
            reservation.setStatut(StatutReservation.CONFIRMEE);
            reservation.setPaiement(paiement);
            reservationDAO.mettreAJourStatut(reservation.getIdReservation(), StatutReservation.CONFIRMEE, conn);

            // Mettre à jour les revenus du loueur si applicable
            if (place.getLoueur() != null) {
                Utilisateur loueur = utilisateurDAO.trouverParId(place.getLoueur().getIdUtilisateur());
                if (loueur instanceof Loueur) {
                    ((Loueur) loueur).ajouterRevenus(prixTotal);
                    utilisateurDAO.mettreAJour(loueur);
                }
            }

            conn.commit();
            return reservation;
        } catch (SQLException | IllegalStateException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    System.err.println("Erreur de rollback : " + ex.getMessage());
                }
            }
            throw new RuntimeException("Erreur lors de la réservation : " + e.getMessage(), e);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    System.err.println("Erreur de fermeture de connexion : " + e.getMessage());
                }
            }
        }
    }

    public boolean annulerReservation(int idReservation) {
        Reservation reservation = reservationDAO.trouverParId(idReservation);
        if (reservation == null) {
            return false;
        }

        reservation.annuler();
        boolean succes = reservationDAO.mettreAJourStatut(idReservation, StatutReservation.ANNULEE);
        if (succes) {
            Paiement paiement = paiementDAO.trouverParReservation(idReservation);
            if (paiement != null) {
                paiement.rembourser();
            }
            return true;
        }
        return false;
    }
}
