package com.parking.dao;

import com.parking.modele.reservation.Paiement;
import com.parking.modele.reservation.Reservation;

import java.sql.*;

// Responsable : Youssef
public class PaiementDAO {

    public Paiement trouverParId(int id) {
        String sql = "SELECT * FROM PAIEMENT WHERE id_paiement = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapperPaiement(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur PaiementDAO.trouverParId : " + e.getMessage());
        }
        return null;
    }

    public Paiement trouverParReservation(int idReservation) {
        String sql = "SELECT * FROM PAIEMENT WHERE id_reservation = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idReservation);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapperPaiement(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur PaiementDAO.trouverParReservation : " + e.getMessage());
        }
        return null;
    }

    public boolean creer(Paiement paiement, Connection conn) throws SQLException {
        String sql = "INSERT INTO PAIEMENT (montant, date_paiement, mode_paiement, id_reservation) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDouble(1, paiement.getMontant());
            ps.setTimestamp(2, Timestamp.valueOf(paiement.getDatePaiement()));
            ps.setString(3, paiement.getModePaiement());
            ps.setInt(4, paiement.getReservation() != null ? paiement.getReservation().getIdReservation() : 0);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        paiement.setIdPaiement(keys.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }

    public boolean creer(Paiement paiement) {
        try (Connection conn = ConnexionBD.getConnection()) {
            return creer(paiement, conn);
        } catch (SQLException e) {
            System.err.println("Erreur PaiementDAO.creer : " + e.getMessage());
        }
        return false;
    }

    public boolean supprimer(int id) {
        String sql = "DELETE FROM PAIEMENT WHERE id_paiement = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur PaiementDAO.supprimer : " + e.getMessage());
        }
        return false;
    }

    private Paiement mapperPaiement(ResultSet rs) throws SQLException {
        int id = rs.getInt("id_paiement");
        double montant = rs.getDouble("montant");
        Timestamp ts = rs.getTimestamp("date_paiement");
        String mode = rs.getString("mode_paiement");
        int idReservation = rs.getInt("id_reservation");

        Reservation reservation = new Reservation();
        reservation.setIdReservation(idReservation);

        return new Paiement(id, montant, ts != null ? ts.toLocalDateTime() : null, mode, reservation);
    }
}
