package com.parking.dao;

import com.parking.modele.parking.Parking;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Accès à la table PARKING. Responsable : Youssef */
public class ParkingDAO {

    public Parking trouverParId(Connection conn, int id) throws SQLException {
        String sql = "SELECT * FROM PARKING WHERE id_parking = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper(rs) : null;
            }
        }
    }

    /** Parkings dans lesquels le loueur possède au moins une place (« Un de mes parkings »). */
    public List<Parking> trouverParLoueur(Connection conn, int idLoueur) throws SQLException {
        String sql = "SELECT DISTINCT pk.* FROM PARKING pk "
                + "JOIN PLACE_PARKING p ON p.id_parking = pk.id_parking "
                + "WHERE p.id_loueur = ? ORDER BY pk.nom";
        List<Parking> liste = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idLoueur);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapper(rs));
                }
            }
        }
        return liste;
    }

    public void creer(Connection conn, Parking parking) throws SQLException {
        String sql = "INSERT INTO PARKING (nom, adresse, latitude, longitude) VALUES (?, ?, ?, ?) RETURNING id_parking";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, parking.getNom());
            ps.setString(2, parking.getAdresse());
            ps.setDouble(3, parking.getLatitude());
            ps.setDouble(4, parking.getLongitude());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                parking.setIdParking(rs.getInt(1));
            }
        }
    }

    public int compter(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM PARKING");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private Parking mapper(ResultSet rs) throws SQLException {
        return new Parking(
                rs.getInt("id_parking"),
                rs.getString("nom"),
                rs.getString("adresse"),
                rs.getDouble("latitude"),
                rs.getDouble("longitude"));
    }
}
