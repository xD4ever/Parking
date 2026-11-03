package com.parking.dao;

import com.parking.modele.parking.Parking;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Responsable : Youssef
public class ParkingDAO {

    public Parking trouverParId(int id) {
        String sql = "SELECT * FROM PARKING WHERE id_parking = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapperParking(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur ParkingDAO.trouverParId : " + e.getMessage());
        }
        return null;
    }

    public List<Parking> trouverTous() {
        List<Parking> liste = new ArrayList<>();
        String sql = "SELECT * FROM PARKING";
        try (Connection conn = ConnexionBD.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                liste.add(mapperParking(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur ParkingDAO.trouverTous : " + e.getMessage());
        }
        return liste;
    }

    public boolean creer(Parking parking) {
        String sql = "INSERT INTO PARKING (nom, adresse, latitude, longitude) VALUES (?, ?, ?, ?)";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, parking.getNom());
            ps.setString(2, parking.getAdresse());
            ps.setDouble(3, parking.getLatitude());
            ps.setDouble(4, parking.getLongitude());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        parking.setIdParking(keys.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Erreur ParkingDAO.creer : " + e.getMessage());
        }
        return false;
    }

    public boolean mettreAJour(Parking parking) {
        String sql = "UPDATE PARKING SET nom = ?, adresse = ?, latitude = ?, longitude = ? WHERE id_parking = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, parking.getNom());
            ps.setString(2, parking.getAdresse());
            ps.setDouble(3, parking.getLatitude());
            ps.setDouble(4, parking.getLongitude());
            ps.setInt(5, parking.getIdParking());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur ParkingDAO.mettreAJour : " + e.getMessage());
        }
        return false;
    }

    public boolean supprimer(int id) {
        String sql = "DELETE FROM PARKING WHERE id_parking = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur ParkingDAO.supprimer : " + e.getMessage());
        }
        return false;
    }

    private Parking mapperParking(ResultSet rs) throws SQLException {
        int id = rs.getInt("id_parking");
        String nom = rs.getString("nom");
        String adresse = rs.getString("adresse");
        double lat = rs.getDouble("latitude");
        double lon = rs.getDouble("longitude");

        return new Parking(id, nom, adresse, lat, lon);
    }
}
