package com.parking.dao;

import com.parking.modele.utilisateur.TypeVehicule;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.modele.utilisateur.Vehicule;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Responsable : Youssef
public class VehiculeDAO {

    public Vehicule trouverParImmatriculation(String immatriculation) {
        String sql = "SELECT * FROM VEHICULE WHERE immatriculation = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, immatriculation);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapperVehicule(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur VehiculeDAO.trouverParImmatriculation : " + e.getMessage());
        }
        return null;
    }

    public List<Vehicule> trouverParUtilisateur(int idUtilisateur) {
        List<Vehicule> liste = new ArrayList<>();
        String sql = "SELECT * FROM VEHICULE WHERE id_utilisateur = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUtilisateur);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapperVehicule(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur VehiculeDAO.trouverParUtilisateur : " + e.getMessage());
        }
        return liste;
    }

    public boolean creer(Vehicule vehicule) {
        String sql = "INSERT INTO VEHICULE (immatriculation, marque, modele, type_vehicule, id_utilisateur) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, vehicule.getImmatriculation());
            ps.setString(2, vehicule.getMarque());
            ps.setString(3, vehicule.getModele());
            ps.setString(4, vehicule.getTypeVehicule() != null ? vehicule.getTypeVehicule().name() : "THERMIQUE");
            ps.setInt(5, vehicule.getProprietaire() != null ? vehicule.getProprietaire().getIdUtilisateur() : 0);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur VehiculeDAO.creer : " + e.getMessage());
        }
        return false;
    }

    public boolean mettreAJour(Vehicule vehicule) {
        String sql = "UPDATE VEHICULE SET marque = ?, modele = ?, type_vehicule = ?, id_utilisateur = ? WHERE immatriculation = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, vehicule.getMarque());
            ps.setString(2, vehicule.getModele());
            ps.setString(3, vehicule.getTypeVehicule() != null ? vehicule.getTypeVehicule().name() : "THERMIQUE");
            ps.setInt(4, vehicule.getProprietaire() != null ? vehicule.getProprietaire().getIdUtilisateur() : 0);
            ps.setString(5, vehicule.getImmatriculation());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur VehiculeDAO.mettreAJour : " + e.getMessage());
        }
        return false;
    }

    public boolean supprimer(String immatriculation) {
        String sql = "DELETE FROM VEHICULE WHERE immatriculation = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, immatriculation);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur VehiculeDAO.supprimer : " + e.getMessage());
        }
        return false;
    }

    private Vehicule mapperVehicule(ResultSet rs) throws SQLException {
        String immat = rs.getString("immatriculation");
        String marque = rs.getString("marque");
        String modele = rs.getString("modele");
        String typeStr = rs.getString("type_vehicule");
        int idUtilisateur = rs.getInt("id_utilisateur");

        TypeVehicule typeVehicule = TypeVehicule.valueOf(typeStr);
        Utilisateur proprietaire = new Utilisateur();
        proprietaire.setIdUtilisateur(idUtilisateur);

        return new Vehicule(immat, marque, modele, typeVehicule, proprietaire);
    }
}
