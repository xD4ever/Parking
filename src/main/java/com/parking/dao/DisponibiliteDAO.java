package com.parking.dao;

import com.parking.modele.parking.Disponibilite;
import com.parking.modele.parking.PlaceParking;
import com.parking.util.Conversion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Accès à la table DISPONIBILITE. Responsable : Youssef */
public class DisponibiliteDAO {

    public List<Disponibilite> trouverParPlace(Connection conn, int idPlace) throws SQLException {
        String sql = "SELECT * FROM DISPONIBILITE WHERE id_place = ? ORDER BY date_debut";
        List<Disponibilite> liste = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPlace);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapper(rs));
                }
            }
        }
        return liste;
    }

    public void creer(Connection conn, Disponibilite d) throws SQLException {
        String sql = "INSERT INTO DISPONIBILITE (date_debut, date_fin, recurrente, id_place) VALUES (?, ?, ?, ?) RETURNING id_disponibilite";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, Conversion.versOffset(d.getDateDebut()));
            ps.setObject(2, Conversion.versOffset(d.getDateFin()));
            ps.setBoolean(3, d.isRecurrente());
            ps.setInt(4, d.getPlace().getIdPlace());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                d.setIdDisponibilite(rs.getInt(1));
            }
        }
    }

    /** Supprime un créneau, seulement s'il appartient bien à la place indiquée. */
    public boolean supprimer(Connection conn, int idDisponibilite, int idPlace) throws SQLException {
        String sql = "DELETE FROM DISPONIBILITE WHERE id_disponibilite = ? AND id_place = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idDisponibilite);
            ps.setInt(2, idPlace);
            return ps.executeUpdate() > 0;
        }
    }

    private Disponibilite mapper(ResultSet rs) throws SQLException {
        PlaceParking place = new PlaceParking();
        place.setIdPlace(rs.getInt("id_place"));
        return new Disponibilite(
                rs.getInt("id_disponibilite"),
                Conversion.lireDate(rs, "date_debut"),
                Conversion.lireDate(rs, "date_fin"),
                rs.getBoolean("recurrente"),
                place);
    }
}
