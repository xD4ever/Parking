package com.parking.dao;

import com.parking.modele.parking.Parking;
import com.parking.modele.parking.PlaceParking;
import com.parking.modele.parking.TypePlace;
import com.parking.modele.utilisateur.Loueur;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Responsable : Youssef
public class PlaceParkingDAO {

    public PlaceParking trouverParId(int id) {
        String sql = "SELECT * FROM PLACE_PARKING WHERE id_place = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapperPlaceParking(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur PlaceParkingDAO.trouverParId : " + e.getMessage());
        }
        return null;
    }

    public List<PlaceParking> trouverParParking(int idParking) {
        List<PlaceParking> liste = new ArrayList<>();
        String sql = "SELECT * FROM PLACE_PARKING WHERE id_parking = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idParking);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapperPlaceParking(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur PlaceParkingDAO.trouverParParking : " + e.getMessage());
        }
        return liste;
    }

    public List<PlaceParking> trouverParLoueur(int idLoueur) {
        List<PlaceParking> liste = new ArrayList<>();
        String sql = "SELECT * FROM PLACE_PARKING WHERE id_loueur = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idLoueur);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapperPlaceParking(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur PlaceParkingDAO.trouverParLoueur : " + e.getMessage());
        }
        return liste;
    }

    public List<PlaceParking> trouverToutes() {
        List<PlaceParking> liste = new ArrayList<>();
        String sql = "SELECT * FROM PLACE_PARKING";
        try (Connection conn = ConnexionBD.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                liste.add(mapperPlaceParking(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur PlaceParkingDAO.trouverToutes : " + e.getMessage());
        }
        return liste;
    }

    public boolean creer(PlaceParking place) {
        String sql = "INSERT INTO PLACE_PARKING (numero, type_place, tarif_horaire, actif, id_parking, id_loueur) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, place.getNumero());
            ps.setString(2, place.getTypePlace() != null ? place.getTypePlace().name() : "STANDARD");
            ps.setDouble(3, place.getTarifHoraire());
            ps.setBoolean(4, place.isActif());
            ps.setInt(5, place.getParking() != null ? place.getParking().getIdParking() : 0);
            ps.setInt(6, place.getLoueur() != null ? place.getLoueur().getIdUtilisateur() : 0);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        place.setIdPlace(keys.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Erreur PlaceParkingDAO.creer : " + e.getMessage());
        }
        return false;
    }

    public boolean mettreAJour(PlaceParking place) {
        String sql = "UPDATE PLACE_PARKING SET numero = ?, type_place = ?, tarif_horaire = ?, actif = ?, id_parking = ?, id_loueur = ? WHERE id_place = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, place.getNumero());
            ps.setString(2, place.getTypePlace() != null ? place.getTypePlace().name() : "STANDARD");
            ps.setDouble(3, place.getTarifHoraire());
            ps.setBoolean(4, place.isActif());
            ps.setInt(5, place.getParking() != null ? place.getParking().getIdParking() : 0);
            ps.setInt(6, place.getLoueur() != null ? place.getLoueur().getIdUtilisateur() : 0);
            ps.setInt(7, place.getIdPlace());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur PlaceParkingDAO.mettreAJour : " + e.getMessage());
        }
        return false;
    }

    public boolean supprimer(int id) {
        String sql = "DELETE FROM PLACE_PARKING WHERE id_place = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur PlaceParkingDAO.supprimer : " + e.getMessage());
        }
        return false;
    }

    private PlaceParking mapperPlaceParking(ResultSet rs) throws SQLException {
        int id = rs.getInt("id_place");
        String numero = rs.getString("numero");
        String typeStr = rs.getString("type_place");
        double tarif = rs.getDouble("tarif_horaire");
        boolean actif = rs.getBoolean("actif");
        int idParking = rs.getInt("id_parking");
        int idLoueur = rs.getInt("id_loueur");

        TypePlace typePlace = TypePlace.valueOf(typeStr);
        Parking parking = new Parking();
        parking.setIdParking(idParking);

        Loueur loueur = new Loueur();
        loueur.setIdUtilisateur(idLoueur);

        return new PlaceParking(id, numero, typePlace, tarif, actif, parking, loueur);
    }
}
