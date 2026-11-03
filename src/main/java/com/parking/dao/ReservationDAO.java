package com.parking.dao;

import com.parking.modele.parking.PlaceParking;
import com.parking.modele.reservation.Reservation;
import com.parking.modele.reservation.StatutReservation;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.modele.utilisateur.Vehicule;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Responsable : Youssef
public class ReservationDAO {

    public Reservation trouverParId(int id) {
        String sql = "SELECT * FROM RESERVATION WHERE id_reservation = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapperReservation(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur ReservationDAO.trouverParId : " + e.getMessage());
        }
        return null;
    }

    public List<Reservation> trouverParUtilisateur(int idUtilisateur) {
        List<Reservation> liste = new ArrayList<>();
        String sql = "SELECT * FROM RESERVATION WHERE id_utilisateur = ? ORDER BY date_debut DESC";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUtilisateur);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapperReservation(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur ReservationDAO.trouverParUtilisateur : " + e.getMessage());
        }
        return liste;
    }

    public List<Reservation> trouverParPlace(int idPlace) {
        List<Reservation> liste = new ArrayList<>();
        String sql = "SELECT * FROM RESERVATION WHERE id_place = ? AND statut != 'ANNULEE' ORDER BY date_debut ASC";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPlace);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapperReservation(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur ReservationDAO.trouverParPlace : " + e.getMessage());
        }
        return liste;
    }

    public boolean existeChevauchement(int idPlace, LocalDateTime debut, LocalDateTime fin, Connection conn) throws SQLException {
        // Concurrency control: SELECT ... FOR UPDATE or check for overlapping non-cancelled reservations
        String sql = "SELECT COUNT(*) FROM RESERVATION WHERE id_place = ? AND statut IN ('CONFIRMEE', 'EN_ATTENTE') " +
                     "AND ((date_debut < ? AND date_fin > ?)) FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPlace);
            ps.setTimestamp(2, Timestamp.valueOf(fin));
            ps.setTimestamp(3, Timestamp.valueOf(debut));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }
        return false;
    }

    public boolean creer(Reservation reservation, Connection conn) throws SQLException {
        String sql = "INSERT INTO RESERVATION (date_debut, date_fin, statut, prix_total, id_utilisateur, immatriculation, id_place) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, Timestamp.valueOf(reservation.getDateDebut()));
            ps.setTimestamp(2, Timestamp.valueOf(reservation.getDateFin()));
            ps.setString(3, reservation.getStatut() != null ? reservation.getStatut().name() : StatutReservation.EN_ATTENTE.name());
            ps.setDouble(4, reservation.getPrixTotal());
            ps.setInt(5, reservation.getConducteur() != null ? reservation.getConducteur().getIdUtilisateur() : 0);
            ps.setString(6, reservation.getVehicule() != null ? reservation.getVehicule().getImmatriculation() : null);
            ps.setInt(7, reservation.getPlace() != null ? reservation.getPlace().getIdPlace() : 0);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        reservation.setIdReservation(keys.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }

    public boolean creer(Reservation reservation) {
        try (Connection conn = ConnexionBD.getConnection()) {
            return creer(reservation, conn);
        } catch (SQLException e) {
            System.err.println("Erreur ReservationDAO.creer : " + e.getMessage());
        }
        return false;
    }

    public boolean mettreAJourStatut(int idReservation, StatutReservation statut, Connection conn) throws SQLException {
        String sql = "UPDATE RESERVATION SET statut = ? WHERE id_reservation = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            ps.setInt(2, idReservation);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean mettreAJourStatut(int idReservation, StatutReservation statut) {
        try (Connection conn = ConnexionBD.getConnection()) {
            return mettreAJourStatut(idReservation, statut, conn);
        } catch (SQLException e) {
            System.err.println("Erreur ReservationDAO.mettreAJourStatut : " + e.getMessage());
        }
        return false;
    }

    public boolean supprimer(int id) {
        String sql = "DELETE FROM RESERVATION WHERE id_reservation = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur ReservationDAO.supprimer : " + e.getMessage());
        }
        return false;
    }

    private Reservation mapperReservation(ResultSet rs) throws SQLException {
        int id = rs.getInt("id_reservation");
        Timestamp debutTs = rs.getTimestamp("date_debut");
        Timestamp finTs = rs.getTimestamp("date_fin");
        String statutStr = rs.getString("statut");
        double prixTotal = rs.getDouble("prix_total");
        int idUtilisateur = rs.getInt("id_utilisateur");
        String immat = rs.getString("immatriculation");
        int idPlace = rs.getInt("id_place");

        LocalDateTime debut = debutTs != null ? debutTs.toLocalDateTime() : null;
        LocalDateTime fin = finTs != null ? finTs.toLocalDateTime() : null;
        StatutReservation statut = StatutReservation.valueOf(statutStr);

        Utilisateur conducteur = new Utilisateur();
        conducteur.setIdUtilisateur(idUtilisateur);

        Vehicule vehicule = new Vehicule();
        vehicule.setImmatriculation(immat);

        PlaceParking place = new PlaceParking();
        place.setIdPlace(idPlace);

        return new Reservation(id, debut, fin, statut, prixTotal, conducteur, vehicule, place);
    }
}
