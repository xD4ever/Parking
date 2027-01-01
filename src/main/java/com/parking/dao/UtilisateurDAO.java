package com.parking.dao;

import com.parking.modele.utilisateur.Administrateur;
import com.parking.modele.utilisateur.Loueur;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.util.Conversion;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Accès à la table UTILISATEUR (JDBC + PreparedStatement uniquement).
 * Responsable : Youssef
 */
public class UtilisateurDAO {

    public Utilisateur trouverParId(Connection conn, int id) throws SQLException {
        String sql = "SELECT * FROM UTILISATEUR WHERE id_utilisateur = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper(rs) : null;
            }
        }
    }

    public Utilisateur trouverParEmail(Connection conn, String email) throws SQLException {
        String sql = "SELECT * FROM UTILISATEUR WHERE email = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper(rs) : null;
            }
        }
    }

    public void creer(Connection conn, Utilisateur u) throws SQLException {
        String sql = "INSERT INTO UTILISATEUR (nom, prenom, email, mot_de_passe_hache, telephone, role) "
                + "VALUES (?, ?, ?, ?, ?, ?) RETURNING id_utilisateur, date_inscription";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, u.getNom());
            ps.setString(2, u.getPrenom());
            ps.setString(3, u.getEmail());
            ps.setString(4, u.getMotDePasseHache());
            ps.setString(5, u.getTelephone());
            ps.setString(6, u.getRole());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                u.setIdUtilisateur(rs.getInt("id_utilisateur"));
                u.setDateInscription(Conversion.lireDate(rs, "date_inscription"));
            }
        }
    }

    public void changerRole(Connection conn, int idUtilisateur, String role) throws SQLException {
        String sql = "UPDATE UTILISATEUR SET role = ? WHERE id_utilisateur = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role);
            ps.setInt(2, idUtilisateur);
            ps.executeUpdate();
        }
    }

    /** Ajoute (ou retire si négatif) un montant aux revenus du loueur, de façon atomique. */
    public void ajouterRevenus(Connection conn, int idLoueur, double euros) throws SQLException {
        String sql = "UPDATE UTILISATEUR SET revenus_totaux = GREATEST(0, revenus_totaux + ?) WHERE id_utilisateur = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, Conversion.versNumeric(euros));
            ps.setInt(2, idLoueur);
            ps.executeUpdate();
        }
    }

    /** Vrai si l'utilisateur a une réservation en cours ou à venir, comme conducteur ou sur une de ses places. */
    public boolean aDesReservationsActives(Connection conn, int id) throws SQLException {
        String sql = "SELECT 1 FROM RESERVATION r JOIN PLACE_PARKING p ON p.id_place = r.id_place "
                + "WHERE (r.id_utilisateur = ? OR p.id_loueur = ?) AND r.statut IN ('EN_ATTENTE', 'CONFIRMEE') "
                + "AND r.date_fin > now() LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean supprimer(Connection conn, int id) throws SQLException {
        String sql = "DELETE FROM UTILISATEUR WHERE id_utilisateur = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public List<Utilisateur> lister(Connection conn, int limite, int decalage) throws SQLException {
        String sql = "SELECT * FROM UTILISATEUR ORDER BY id_utilisateur LIMIT ? OFFSET ?";
        List<Utilisateur> liste = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limite);
            ps.setInt(2, decalage);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapper(rs));
                }
            }
        }
        return liste;
    }

    public int compter(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM UTILISATEUR");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** Recrée le bon objet Java selon la colonne role (héritage en table unique). */
    private Utilisateur mapper(ResultSet rs) throws SQLException {
        int id = rs.getInt("id_utilisateur");
        String nom = rs.getString("nom");
        String prenom = rs.getString("prenom");
        String email = rs.getString("email");
        String hache = rs.getString("mot_de_passe_hache");
        String tel = rs.getString("telephone");
        var date = Conversion.lireDate(rs, "date_inscription");
        String role = rs.getString("role");

        switch (role) {
            case "LOUEUR":
                return new Loueur(id, nom, prenom, email, hache, tel, date, rs.getDouble("revenus_totaux"));
            case "ADMIN":
                return new Administrateur(id, nom, prenom, email, hache, tel, date);
            default:
                return new Utilisateur(id, nom, prenom, email, hache, tel, date, role);
        }
    }
}
