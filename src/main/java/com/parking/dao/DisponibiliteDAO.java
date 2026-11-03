package com.parking.dao;

import com.parking.modele.parking.Disponibilite;
import com.parking.modele.parking.PlaceParking;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Responsable : Youssef
public class DisponibiliteDAO {

    public Disponibilite trouverParId(int id) {
        String sql = "SELECT * FROM DISPONIBILITE WHERE id_disponibilite = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapperDisponibilite(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur DisponibiliteDAO.trouverParId : " + e.getMessage());
        }
        return null;
    }

    public List<Disponibilite> trouverParPlace(int idPlace) {
        List<Disponibilite> liste = new ArrayList<>();
        String sql = "SELECT * FROM DISPONIBILITE WHERE id_place = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPlace);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapperDisponibilite(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur DisponibiliteDAO.trouverParPlace : " + e.getMessage());
        }
        return liste;
    }

    public boolean creer(Disponibilite disponibilite) {
        String sql = "INSERT INTO DISPONIBILITE (date_debut, date_fin, recurrente, id_place) VALUES (?, ?, ?, ?)";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, Timestamp.valueOf(disponibilite.getDateDebut()));
            ps.setTimestamp(2, Timestamp.valueOf(disponibilite.getDateFin()));
            ps.setBoolean(3, disponibilite.isRecurrente());
            ps.setInt(4, disponibilite.getPlace() != null ? disponibilite.getPlace().getIdPlace() : 0);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        disponibilite.setIdDisponibilite(keys.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Erreur DisponibiliteDAO.creer : " + e.getMessage());
        }
        return false;
    }

    public boolean mettreAJour(Disponibilite disponibilite) {
        String sql = "UPDATE DISPONIBILITE SET date_debut = ?, date_fin = ?, recurrente = ?, id_place = ? WHERE id_disponibilite = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(disponibilite.getDateDebut()));
            ps.setTimestamp(2, Timestamp.valueOf(disponibilite.getDateFin()));
            ps.setBoolean(3, disponibilite.isRecurrente());
            ps.setInt(4, disponibilite.getPlace() != null ? disponibilite.getPlace().getIdPlace() : 0);
            ps.setInt(5, disponibilite.getIdDisponibilite());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur DisponibiliteDAO.mettreAJour : " + e.getMessage());
        }
        return false;
    }

    public boolean supprimer(int id) {
        String sql = "DELETE FROM DISPONIBILITE WHERE id_disponibilite = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur DisponibiliteDAO.supprimer : " + e.getMessage());
        }
        return false;
    }

    private Disponibilite mapperDisponibilite(ResultSet rs) throws SQLException {
        int id = rs.getInt("id_disponibilite");
        Timestamp debutTs = rs.getTimestamp("date_debut");
        Timestamp finTs = rs.getTimestamp("date_fin");
        boolean recurrente = rs.getBoolean("recurrente");
        int idPlace = rs.getInt("id_place");

        LocalDateTime debut = debutTs != null ? debutTs.toLocalDateTime() : null;
        LocalDateTime fin = finTs != null ? finTs.toLocalDateTime() : null;

        PlaceParking place = new PlaceParking();
        place.setIdPlace(idPlace);

        return new Disponibilite(id, debut, fin, recurrente, place);
    }
}
