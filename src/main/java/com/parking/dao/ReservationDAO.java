package com.parking.dao;

import com.parking.modele.parking.Parking;
import com.parking.modele.parking.PlaceParking;
import com.parking.modele.parking.TypePlace;
import com.parking.modele.reservation.Paiement;
import com.parking.modele.reservation.Reservation;
import com.parking.modele.reservation.StatutReservation;
import com.parking.modele.utilisateur.Loueur;
import com.parking.modele.utilisateur.TypeVehicule;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.modele.utilisateur.Vehicule;
import com.parking.util.Conversion;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Accès à la table RESERVATION (jointe à la place, au parking, au véhicule et au paiement). Responsable : Youssef */
public class ReservationDAO {

    private static final String SELECT_RESERVATION =
            "SELECT r.*, p.numero, p.type_place, p.tarif_horaire, p.id_loueur, p.id_parking, "
                    + "pk.nom AS pk_nom, pk.adresse AS pk_adresse, "
                    + "v.marque, v.modele, v.type_vehicule, "
                    + "u.nom AS u_nom, u.prenom AS u_prenom, u.email AS u_email, "
                    + "pa.id_paiement, pa.montant, pa.date_paiement, pa.mode_paiement "
                    + "FROM RESERVATION r "
                    + "JOIN PLACE_PARKING p ON p.id_place = r.id_place "
                    + "JOIN PARKING pk ON pk.id_parking = p.id_parking "
                    + "JOIN VEHICULE v ON v.immatriculation = r.immatriculation "
                    + "JOIN UTILISATEUR u ON u.id_utilisateur = r.id_utilisateur "
                    + "LEFT JOIN PAIEMENT pa ON pa.id_reservation = r.id_reservation ";

    public Reservation trouverParId(Connection conn, int id) throws SQLException {
        String sql = SELECT_RESERVATION + "WHERE r.id_reservation = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapper(rs) : null;
            }
        }
    }

    /** Verrouille la ligne de la réservation (utilisé avant un paiement ou une annulation). */
    public Reservation verrouiller(Connection conn, int id) throws SQLException {
        String sql = "SELECT id_reservation FROM RESERVATION WHERE id_reservation = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
            }
        }
        return trouverParId(conn, id);
    }

    /** Historique d'un conducteur, filtré par statut si statut != null, avec pagination. */
    public List<Reservation> trouverParUtilisateur(Connection conn, int idUtilisateur, StatutReservation statut,
                                                   int limite, int decalage) throws SQLException {
        String sql = SELECT_RESERVATION
                + "WHERE r.id_utilisateur = ? AND (CAST(? AS VARCHAR) IS NULL OR r.statut = ?) "
                + "ORDER BY r.date_debut DESC LIMIT ? OFFSET ?";
        String s = statut == null ? null : statut.name();
        List<Reservation> liste = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUtilisateur);
            ps.setString(2, s);
            ps.setString(3, s);
            ps.setInt(4, limite);
            ps.setInt(5, decalage);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapper(rs));
                }
            }
        }
        return liste;
    }

    /** Toutes les réservations (administration), filtrées par statut si statut != null, plus récentes d'abord. */
    public List<Reservation> lister(Connection conn, StatutReservation statut, int limite, int decalage) throws SQLException {
        String sql = SELECT_RESERVATION
                + "WHERE (CAST(? AS VARCHAR) IS NULL OR r.statut = ?) "
                + "ORDER BY r.date_debut DESC, r.id_reservation DESC LIMIT ? OFFSET ?";
        String s = statut == null ? null : statut.name();
        List<Reservation> liste = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, s);
            ps.setString(2, s);
            ps.setInt(3, limite);
            ps.setInt(4, decalage);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapper(rs));
                }
            }
        }
        return liste;
    }

    public int compter(Connection conn, StatutReservation statut) throws SQLException {
        String sql = "SELECT COUNT(*) FROM RESERVATION WHERE (CAST(? AS VARCHAR) IS NULL OR statut = ?)";
        String s = statut == null ? null : statut.name();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, s);
            ps.setString(2, s);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public int compterParUtilisateur(Connection conn, int idUtilisateur, StatutReservation statut) throws SQLException {
        String sql = "SELECT COUNT(*) FROM RESERVATION WHERE id_utilisateur = ? AND (CAST(? AS VARCHAR) IS NULL OR statut = ?)";
        String s = statut == null ? null : statut.name();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUtilisateur);
            ps.setString(2, s);
            ps.setString(3, s);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Réservations actives (EN_ATTENTE / CONFIRMEE) d'une place qui finissent après « depuis ». */
    public List<Reservation> creneauxOccupes(Connection conn, int idPlace, LocalDateTime depuis) throws SQLException {
        String sql = SELECT_RESERVATION
                + "WHERE r.id_place = ? AND r.statut IN ('EN_ATTENTE', 'CONFIRMEE') AND r.date_fin > ? ORDER BY r.date_debut";
        List<Reservation> liste = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPlace);
            ps.setObject(2, Conversion.versOffset(depuis));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapper(rs));
                }
            }
        }
        return liste;
    }

    /**
     * Anti-double-réservation : cherche les réservations actives de la place qui chevauchent [debut, fin]
     * et les VERROUILLE (SELECT ... FOR UPDATE) jusqu'à la fin de la transaction.
     */
    public List<Integer> verrouillerChevauchementsPlace(Connection conn, int idPlace,
                                                        LocalDateTime debut, LocalDateTime fin) throws SQLException {
        String sql = "SELECT id_reservation FROM RESERVATION "
                + "WHERE id_place = ? AND statut IN ('EN_ATTENTE', 'CONFIRMEE') AND date_debut < ? AND date_fin > ? "
                + "FOR UPDATE";
        return ids(conn, sql, idPlace, debut, fin);
    }

    /** Même vérification pour le véhicule : un véhicule ne peut pas être à deux endroits en même temps. */
    public List<Integer> verrouillerChevauchementsVehicule(Connection conn, String immatriculation,
                                                           LocalDateTime debut, LocalDateTime fin) throws SQLException {
        String sql = "SELECT id_reservation FROM RESERVATION "
                + "WHERE immatriculation = ? AND statut IN ('EN_ATTENTE', 'CONFIRMEE') AND date_debut < ? AND date_fin > ? "
                + "FOR UPDATE";
        return ids(conn, sql, immatriculation, debut, fin);
    }

    public void creer(Connection conn, Reservation r) throws SQLException {
        String sql = "INSERT INTO RESERVATION (date_debut, date_fin, statut, prix_total, id_utilisateur, immatriculation, id_place) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id_reservation";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, Conversion.versOffset(r.getDateDebut()));
            ps.setObject(2, Conversion.versOffset(r.getDateFin()));
            ps.setString(3, r.getStatut().name());
            ps.setBigDecimal(4, Conversion.versNumeric(r.getPrixTotal()));
            ps.setInt(5, r.getConducteur().getIdUtilisateur());
            ps.setString(6, r.getVehicule().getImmatriculation());
            ps.setInt(7, r.getPlace().getIdPlace());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                r.setIdReservation(rs.getInt(1));
            }
        }
    }

    public void changerStatut(Connection conn, int idReservation, StatutReservation statut) throws SQLException {
        String sql = "UPDATE RESERVATION SET statut = ?, mis_a_jour_le = now() WHERE id_reservation = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            ps.setInt(2, idReservation);
            ps.executeUpdate();
        }
    }

    /** Annule les réservations EN_ATTENTE jamais payées : la place redevient libre. */
    public int expirerAttentes(Connection conn, int minutes) throws SQLException {
        String sql = "UPDATE RESERVATION SET statut = 'ANNULEE', mis_a_jour_le = now() "
                + "WHERE statut = 'EN_ATTENTE' AND cree_le < now() - make_interval(mins => ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, minutes);
            return ps.executeUpdate();
        }
    }

    /** Passe en TERMINEE les réservations confirmées dont le créneau est fini. */
    public int marquerTerminees(Connection conn) throws SQLException {
        String sql = "UPDATE RESERVATION SET statut = 'TERMINEE', mis_a_jour_le = now() "
                + "WHERE statut = 'CONFIRMEE' AND date_fin <= now()";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            return ps.executeUpdate();
        }
    }

    /** Nombre de réservations confirmées à venir sur les places d'un loueur. */
    public int compterAVenirPourLoueur(Connection conn, int idLoueur) throws SQLException {
        String sql = "SELECT COUNT(*) FROM RESERVATION r JOIN PLACE_PARKING p ON p.id_place = r.id_place "
                + "WHERE p.id_loueur = ? AND r.statut = 'CONFIRMEE' AND r.date_debut > now()";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idLoueur);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Vrai si le véhicule a une réservation active non terminée (on ne peut alors pas le supprimer). */
    public boolean vehiculeAReservationActive(Connection conn, String immatriculation) throws SQLException {
        String sql = "SELECT 1 FROM RESERVATION WHERE immatriculation = ? AND statut IN ('EN_ATTENTE', 'CONFIRMEE') AND date_fin > now()";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, immatriculation);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // --- Outils internes ---

    private List<Integer> ids(Connection conn, String sql, Object cle, LocalDateTime debut, LocalDateTime fin) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, cle);
            ps.setObject(2, Conversion.versOffset(fin));
            ps.setObject(3, Conversion.versOffset(debut));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }

    private Reservation mapper(ResultSet rs) throws SQLException {
        Utilisateur conducteur = new Utilisateur();
        conducteur.setIdUtilisateur(rs.getInt("id_utilisateur"));
        conducteur.setNom(rs.getString("u_nom"));
        conducteur.setPrenom(rs.getString("u_prenom"));
        conducteur.setEmail(rs.getString("u_email"));

        Parking parking = new Parking(rs.getInt("id_parking"), rs.getString("pk_nom"), rs.getString("pk_adresse"), 0, 0);
        Loueur loueur = new Loueur();
        loueur.setIdUtilisateur(rs.getInt("id_loueur"));
        PlaceParking place = new PlaceParking(rs.getInt("id_place"), rs.getString("numero"),
                TypePlace.valueOf(rs.getString("type_place")), rs.getDouble("tarif_horaire"), true, parking, loueur);

        Vehicule vehicule = new Vehicule(rs.getString("immatriculation"), rs.getString("marque"),
                rs.getString("modele"), TypeVehicule.valueOf(rs.getString("type_vehicule")), conducteur);

        Reservation r = new Reservation(
                rs.getInt("id_reservation"),
                Conversion.lireDate(rs, "date_debut"),
                Conversion.lireDate(rs, "date_fin"),
                StatutReservation.valueOf(rs.getString("statut")),
                rs.getDouble("prix_total"),
                conducteur, vehicule, place);
        r.setCreeLe(Conversion.lireDate(rs, "cree_le"));
        r.setMisAJourLe(Conversion.lireDate(rs, "mis_a_jour_le"));

        int idPaiement = rs.getInt("id_paiement");
        if (!rs.wasNull()) {
            r.setPaiement(new Paiement(idPaiement, rs.getDouble("montant"),
                    Conversion.lireDate(rs, "date_paiement"), rs.getString("mode_paiement"), r));
        }
        return r;
    }
}
