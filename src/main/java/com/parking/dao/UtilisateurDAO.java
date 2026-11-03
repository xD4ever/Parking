package com.parking.dao;

import com.parking.modele.utilisateur.Administrateur;
import com.parking.modele.utilisateur.Loueur;
import com.parking.modele.utilisateur.Utilisateur;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Responsable : Youssef
public class UtilisateurDAO {

    public Utilisateur trouverParId(int id) {
        String sql = "SELECT * FROM UTILISATEUR WHERE id_utilisateur = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapperUtilisateur(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur UtilisateurDAO.trouverParId : " + e.getMessage());
        }
        return null;
    }

    public Utilisateur trouverParEmail(String email) {
        String sql = "SELECT * FROM UTILISATEUR WHERE email = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapperUtilisateur(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur UtilisateurDAO.trouverParEmail : " + e.getMessage());
        }
        return null;
    }

    public boolean creer(Utilisateur utilisateur) {
        String sql = "INSERT INTO UTILISATEUR (nom, prenom, email, mot_de_passe_hache, telephone, date_inscription, role, revenus_totaux) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, utilisateur.getNom());
            ps.setString(2, utilisateur.getPrenom());
            ps.setString(3, utilisateur.getEmail());
            ps.setString(4, utilisateur.getMotDePasseHache());
            ps.setString(5, utilisateur.getTelephone());
            ps.setTimestamp(6, Timestamp.valueOf(utilisateur.getDateInscription()));
            ps.setString(7, utilisateur.getRole());

            double revenus = (utilisateur instanceof Loueur) ? ((Loueur) utilisateur).getRevenusTotaux() : 0.0;
            ps.setDouble(8, revenus);

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        utilisateur.setIdUtilisateur(keys.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Erreur UtilisateurDAO.creer : " + e.getMessage());
        }
        return false;
    }

    public boolean mettreAJour(Utilisateur utilisateur) {
        String sql = "UPDATE UTILISATEUR SET nom = ?, prenom = ?, email = ?, telephone = ?, role = ?, revenus_totaux = ? WHERE id_utilisateur = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, utilisateur.getNom());
            ps.setString(2, utilisateur.getPrenom());
            ps.setString(3, utilisateur.getEmail());
            ps.setString(4, utilisateur.getTelephone());
            ps.setString(5, utilisateur.getRole());
            double revenus = (utilisateur instanceof Loueur) ? ((Loueur) utilisateur).getRevenusTotaux() : 0.0;
            ps.setDouble(6, revenus);
            ps.setInt(7, utilisateur.getIdUtilisateur());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur UtilisateurDAO.mettreAJour : " + e.getMessage());
        }
        return false;
    }

    public boolean supprimer(int id) {
        String sql = "DELETE FROM UTILISATEUR WHERE id_utilisateur = ?";
        try (Connection conn = ConnexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur UtilisateurDAO.supprimer : " + e.getMessage());
        }
        return false;
    }

    public List<Utilisateur> trouverTous() {
        List<Utilisateur> liste = new ArrayList<>();
        String sql = "SELECT * FROM UTILISATEUR";
        try (Connection conn = ConnexionBD.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                liste.add(mapperUtilisateur(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur UtilisateurDAO.trouverTous : " + e.getMessage());
        }
        return liste;
    }

    private Utilisateur mapperUtilisateur(ResultSet rs) throws SQLException {
        String role = rs.getString("role");
        int id = rs.getInt("id_utilisateur");
        String nom = rs.getString("nom");
        String prenom = rs.getString("prenom");
        String email = rs.getString("email");
        String mdp = rs.getString("mot_de_passe_hache");
        String tel = rs.getString("telephone");
        Timestamp ts = rs.getTimestamp("date_inscription");
        double revenus = rs.getDouble("revenus_totaux");

        if ("LOUEUR".equalsIgnoreCase(role)) {
            return new Loueur(id, nom, prenom, email, mdp, tel, ts != null ? ts.toLocalDateTime() : null, revenus);
        } else if ("ADMIN".equalsIgnoreCase(role)) {
            return new Administrateur(id, nom, prenom, email, mdp, tel, ts != null ? ts.toLocalDateTime() : null);
        } else {
            return new Utilisateur(id, nom, prenom, email, mdp, tel, ts != null ? ts.toLocalDateTime() : null, role);
        }
    }
}
