package com.parking.dao;

import com.parking.modele.parking.Parking;
import com.parking.modele.parking.PlaceParking;
import com.parking.modele.parking.StatutValidation;
import com.parking.modele.parking.TypePlace;
import com.parking.modele.utilisateur.Loueur;
import com.parking.util.Conversion;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Accès à la table PLACE_PARKING (toujours jointe à PARKING). Responsable : Youssef */
public class PlaceParkingDAO {

    private static final String SELECT_PLACE =
            "SELECT p.*, pk.nom AS pk_nom, pk.adresse AS pk_adresse, pk.latitude AS pk_latitude, pk.longitude AS pk_longitude "
                    + "FROM PLACE_PARKING p JOIN PARKING pk ON pk.id_parking = p.id_parking ";

    public PlaceParking trouverParId(Connection conn, int id) throws SQLException {
        return premier(conn, SELECT_PLACE + "WHERE p.id_place = ?", id);
    }

    /**
     * Lit la place ET pose un verrou exclusif sur sa ligne jusqu'à la fin de la transaction.
     * Deux réservations simultanées sur la même place sont donc traitées l'une après l'autre.
     */
    public PlaceParking verrouiller(Connection conn, int id) throws SQLException {
        return premier(conn, SELECT_PLACE + "WHERE p.id_place = ? FOR UPDATE OF p", id);
    }

    public List<PlaceParking> trouverParLoueur(Connection conn, int idLoueur) throws SQLException {
        return liste(conn, SELECT_PLACE + "WHERE p.id_loueur = ? ORDER BY p.id_place", idLoueur);
    }

    public List<PlaceParking> trouverParParking(Connection conn, int idParking) throws SQLException {
        return liste(conn, SELECT_PLACE + "WHERE p.id_parking = ? ORDER BY p.numero", idParking);
    }

    public List<PlaceParking> trouverParStatut(Connection conn, StatutValidation statut) throws SQLException {
        String sql = SELECT_PLACE + "WHERE p.statut_validation = ? ORDER BY p.mis_a_jour_le";
        List<PlaceParking> res = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(mapper(rs));
                }
            }
        }
        return res;
    }

    public List<PlaceParking> trouverToutes(Connection conn) throws SQLException {
        return liste(conn, SELECT_PLACE + "ORDER BY p.id_place");
    }

    /**
     * Places candidates pour une recherche : actives, validées, d'un type compatible,
     * et sans réservation active qui chevauche [debut, fin].
     * Le filtrage par créneaux de disponibilité et par distance est fait ensuite en Java.
     */
    public List<PlaceParking> chercherLibres(Connection conn, List<TypePlace> types,
                                             LocalDateTime debut, LocalDateTime fin) throws SQLException {
        String sql = SELECT_PLACE
                + "WHERE p.actif = TRUE AND p.statut_validation = 'VALIDEE' "
                + "AND p.type_place = ANY (?) "
                + "AND NOT EXISTS (SELECT 1 FROM RESERVATION r WHERE r.id_place = p.id_place "
                + "    AND r.statut IN ('EN_ATTENTE', 'CONFIRMEE') AND r.date_debut < ? AND r.date_fin > ?) "
                + "ORDER BY p.id_place";
        String[] noms = types.stream().map(Enum::name).toArray(String[]::new);
        List<PlaceParking> res = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setArray(1, conn.createArrayOf("varchar", noms));
            ps.setObject(2, Conversion.versOffset(fin));
            ps.setObject(3, Conversion.versOffset(debut));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(mapper(rs));
                }
            }
        }
        return res;
    }

    public void creer(Connection conn, PlaceParking place) throws SQLException {
        String sql = "INSERT INTO PLACE_PARKING (numero, type_place, tarif_horaire, actif, id_parking, id_loueur, statut_validation) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id_place, mis_a_jour_le";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, place.getNumero());
            ps.setString(2, place.getTypePlace().name());
            ps.setBigDecimal(3, Conversion.versNumeric(place.getTarifHoraire()));
            ps.setBoolean(4, place.isActif());
            ps.setInt(5, place.getParking().getIdParking());
            ps.setInt(6, place.getLoueur().getIdUtilisateur());
            ps.setString(7, place.getStatutValidation().name());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                place.setIdPlace(rs.getInt("id_place"));
                place.setMisAJourLe(Conversion.lireDate(rs, "mis_a_jour_le"));
            }
        }
    }

    public void mettreAJour(Connection conn, PlaceParking place) throws SQLException {
        String sql = "UPDATE PLACE_PARKING SET numero = ?, type_place = ?, tarif_horaire = ?, actif = ?, "
                + "statut_validation = ?, mis_a_jour_le = now() WHERE id_place = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, place.getNumero());
            ps.setString(2, place.getTypePlace().name());
            ps.setBigDecimal(3, Conversion.versNumeric(place.getTarifHoraire()));
            ps.setBoolean(4, place.isActif());
            ps.setString(5, place.getStatutValidation().name());
            ps.setInt(6, place.getIdPlace());
            ps.executeUpdate();
        }
    }

    public int compterParStatut(Connection conn, StatutValidation statut) throws SQLException {
        String sql = "SELECT COUNT(*) FROM PLACE_PARKING WHERE statut_validation = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // --- Raccourcis sans connexion (utilisés par MenuConsole) ---

    public List<PlaceParking> trouverParLoueur(int idLoueur) {
        return ConnexionBD.avec(conn -> trouverParLoueur(conn, idLoueur));
    }

    public List<PlaceParking> trouverToutes() {
        return ConnexionBD.avec(this::trouverToutes);
    }

    // --- Outils internes ---

    private PlaceParking premier(Connection conn, String sql, int id) throws SQLException {
        List<PlaceParking> res = liste(conn, sql, id);
        return res.isEmpty() ? null : res.get(0);
    }

    private List<PlaceParking> liste(Connection conn, String sql, Integer... params) throws SQLException {
        List<PlaceParking> res = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setInt(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(mapper(rs));
                }
            }
        }
        return res;
    }

    private PlaceParking mapper(ResultSet rs) throws SQLException {
        Parking parking = new Parking(
                rs.getInt("id_parking"),
                rs.getString("pk_nom"),
                rs.getString("pk_adresse"),
                rs.getDouble("pk_latitude"),
                rs.getDouble("pk_longitude"));

        Loueur loueur = new Loueur();
        loueur.setIdUtilisateur(rs.getInt("id_loueur"));

        PlaceParking place = new PlaceParking(
                rs.getInt("id_place"),
                rs.getString("numero"),
                TypePlace.valueOf(rs.getString("type_place")),
                rs.getDouble("tarif_horaire"),
                rs.getBoolean("actif"),
                parking,
                loueur);
        place.setStatutValidation(StatutValidation.valueOf(rs.getString("statut_validation")));
        place.setMisAJourLe(Conversion.lireDate(rs, "mis_a_jour_le"));
        return place;
    }
}
