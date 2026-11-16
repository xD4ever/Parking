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

/** Accès à la table VEHICULE. Responsable : Youssef */
public class VehiculeDAO {

    public Vehicule trouverParImmatriculation(Connection conn, String immatriculation) throws SQLException {
        String sql = "SELECT * FROM VEHICULE WHERE immatriculation = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, immatriculation);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper(rs) : null;
            }
        }
    }

    public List<Vehicule> trouverParUtilisateur(Connection conn, int idUtilisateur) throws SQLException {
        String sql = "SELECT * FROM VEHICULE WHERE id_utilisateur = ? ORDER BY marque, modele";
        List<Vehicule> liste = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUtilisateur);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapper(rs));
                }
            }
        }
        return liste;
    }

    public void creer(Connection conn, Vehicule v) throws SQLException {
        String sql = "INSERT INTO VEHICULE (immatriculation, marque, modele, type_vehicule, id_utilisateur) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, v.getImmatriculation());
            ps.setString(2, v.getMarque());
            ps.setString(3, v.getModele());
            ps.setString(4, v.getTypeVehicule().name());
            ps.setInt(5, v.getProprietaire().getIdUtilisateur());
            ps.executeUpdate();
        }
    }

    public boolean supprimer(Connection conn, String immatriculation) throws SQLException {
        String sql = "DELETE FROM VEHICULE WHERE immatriculation = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, immatriculation);
            return ps.executeUpdate() > 0;
        }
    }

    // --- Raccourcis sans connexion (utilisés par MenuConsole) ---

    public List<Vehicule> trouverParUtilisateur(int idUtilisateur) {
        return ConnexionBD.avec(conn -> trouverParUtilisateur(conn, idUtilisateur));
    }

    public boolean creer(Vehicule v) {
        ConnexionBD.avec(conn -> {
            creer(conn, v);
            return null;
        });
        return true;
    }

    private Vehicule mapper(ResultSet rs) throws SQLException {
        Utilisateur proprietaire = new Utilisateur();
        proprietaire.setIdUtilisateur(rs.getInt("id_utilisateur"));
        return new Vehicule(
                rs.getString("immatriculation"),
                rs.getString("marque"),
                rs.getString("modele"),
                TypeVehicule.valueOf(rs.getString("type_vehicule")),
                proprietaire);
    }
}
