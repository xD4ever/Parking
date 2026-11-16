package com.parking.dao;

import com.parking.modele.reservation.Paiement;
import com.parking.util.Conversion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Accès à la table PAIEMENT. Responsable : Youssef */
public class PaiementDAO {

    public void creer(Connection conn, Paiement p) throws SQLException {
        String sql = "INSERT INTO PAIEMENT (montant, mode_paiement, id_reservation) VALUES (?, ?, ?) "
                + "RETURNING id_paiement, date_paiement";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, Conversion.versNumeric(p.getMontant()));
            ps.setString(2, p.getModePaiement());
            ps.setInt(3, p.getReservation().getIdReservation());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                p.setIdPaiement(rs.getInt("id_paiement"));
                p.setDatePaiement(Conversion.lireDate(rs, "date_paiement"));
            }
        }
    }

    /**
     * Revenus d'un loueur regroupés par mois ("2026-11" -> euros),
     * en ne comptant que les réservations payées et non annulées.
     */
    public Map<String, Double> revenusParMois(Connection conn, int idLoueur) throws SQLException {
        String sql = "SELECT to_char(pa.date_paiement AT TIME ZONE ?, 'YYYY-MM') AS mois, SUM(pa.montant) AS total "
                + "FROM PAIEMENT pa "
                + "JOIN RESERVATION r ON r.id_reservation = pa.id_reservation "
                + "JOIN PLACE_PARKING p ON p.id_place = r.id_place "
                + "WHERE p.id_loueur = ? AND r.statut IN ('CONFIRMEE', 'TERMINEE') "
                + "GROUP BY mois ORDER BY mois";
        Map<String, Double> res = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, Conversion.fuseau().getId());
            ps.setInt(2, idLoueur);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.put(rs.getString("mois"), rs.getDouble("total"));
                }
            }
        }
        return res;
    }
}
