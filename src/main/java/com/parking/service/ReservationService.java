package com.parking.service;

import com.parking.dao.*;
import com.parking.modele.parking.Disponibilite;
import com.parking.modele.parking.PlaceParking;
import com.parking.modele.utilisateur.TypeVehicule;
import com.parking.modele.reservation.ModePaiement;
import com.parking.modele.reservation.Paiement;
import com.parking.modele.reservation.Reservation;
import com.parking.modele.reservation.StatutReservation;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.modele.utilisateur.Vehicule;
import com.parking.util.Conversion;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Réservation, paiement et annulation (cahier des charges 2.3.4, séquence 4, section 6.2).
 * Responsable : Mohamed
 */
public class ReservationService {

    /** Résultat d'un paiement : accepté ou non, et la réservation à jour. */
    public record ResultatPaiement(boolean accepte, Reservation reservation) {
    }

    private final PlaceParkingDAO placeDAO = new PlaceParkingDAO();
    private final VehiculeDAO vehiculeDAO = new VehiculeDAO();
    private final DisponibiliteDAO disponibiliteDAO = new DisponibiliteDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final PaiementDAO paiementDAO = new PaiementDAO();
    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private final BanqueSimulee banque;
    private final int minutesAttente;
    private final int dureeMaxHeures;
    private final long supplementChoixPlaceCentimes;
    private final RechercheService recherche;

    public ReservationService() {
        this(new BanqueSimulee(BanqueSimulee.Mode.ACCEPTER), 15, 720);
    }

    public ReservationService(BanqueSimulee banque, int minutesAttente, int dureeMaxHeures) {
        this(banque, minutesAttente, dureeMaxHeures, 100);
    }

    /** supplementChoixPlaceCentimes : ajouté au prix quand le conducteur choisit lui-même sa place (1 € par défaut). */
    public ReservationService(BanqueSimulee banque, int minutesAttente, int dureeMaxHeures, long supplementChoixPlaceCentimes) {
        this.supplementChoixPlaceCentimes = supplementChoixPlaceCentimes;
        this.recherche = new RechercheService(minutesAttente);
        this.banque = banque;
        this.minutesAttente = minutesAttente;
        this.dureeMaxHeures = dureeMaxHeures;
    }

    /**
     * Crée une réservation EN_ATTENTE, sans risque de double réservation :
     *  - une seule transaction en isolation SERIALIZABLE ;
     *  - la place est verrouillée (SELECT ... FOR UPDATE) puis on vérifie le créneau ;
     *  - en cas de conflit : rollback et erreur 409 avec l'état à jour de la place.
     * La contrainte d'exclusion GiST de la base protège aussi en dernier recours.
     */
    public Reservation creer(Utilisateur conducteur, int idPlace, String immatriculation,
                             LocalDateTime debut, int dureeHeures) {
        return creer(conducteur, idPlace, immatriculation, debut, dureeHeures, false);
    }

    /**
     * Réserve dans un parking sans choisir sa place : la place est attribuée parmi celles qui sont libres et
     * compatibles avec le véhicule (borne d'abord pour une voiture électrique, puis la moins chère).
     * Si quelqu'un prend cette place au même moment, la suivante est essayée.
     */
    public Reservation creerDansParking(Utilisateur conducteur, int idParking, String immatriculation,
                                        LocalDateTime debut, int dureeHeures) {
        String immat = CompteService.normaliser(immatriculation);
        Vehicule vehicule = ConnexionBD.avec(conn -> vehiculeDAO.trouverParImmatriculation(conn, immat));
        if (vehicule == null || vehicule.getProprietaire().getIdUtilisateur() != conducteur.getIdUtilisateur()) {
            throw ErreurMetier.introuvable("VEHICULE_INTROUVABLE", "Véhicule introuvable dans votre compte");
        }
        TypeVehicule type = vehicule.getTypeVehicule();
        List<PlaceParking> candidates = recherche.disponibiliteParking(idParking, debut, dureeHeures, type).places().stream()
                .filter(e -> e.libre() && e.compatible())
                .map(RechercheService.EtatPlace::place)
                .sorted(RechercheService.ordreAttribution(type))
                .toList();
        for (PlaceParking place : candidates) {
            try {
                return creer(conducteur, place.getIdPlace(), immat, debut, dureeHeures, false);
            } catch (ErreurMetier e) {
                if (!"PLACE_DEJA_RESERVEE".equals(e.getCode())) {
                    throw e;
                }
            }
        }
        throw ErreurMetier.conflit("AUCUNE_PLACE_LIBRE",
                "Plus aucune place compatible avec ton véhicule n'est libre dans ce parking sur ce créneau", null);
    }

    /** Supplément (centimes) quand le conducteur choisit sa place exacte. */
    public long getSupplementChoixPlaceCentimes() {
        return supplementChoixPlaceCentimes;
    }

    /**
     * choixPlace : le conducteur a choisi lui-même cette place (plan du parking) ; le supplément est ajouté au prix.
     */
    public Reservation creer(Utilisateur conducteur, int idPlace, String immatriculation,
                             LocalDateTime debut, int dureeHeures, boolean choixPlace) {
        if (debut == null) {
            throw ErreurMetier.invalide("PARAMETRE_INVALIDE", "La date de début est obligatoire");
        }
        if (dureeHeures < 1 || dureeHeures > dureeMaxHeures) {
            throw ErreurMetier.invalide("DUREE_INVALIDE", "La durée doit être comprise entre 1 et " + dureeMaxHeures + " heures");
        }
        if (debut.isBefore(Conversion.maintenant().minusMinutes(15))) {
            throw ErreurMetier.regle("DATE_PASSEE", "On ne peut pas réserver dans le passé");
        }
        LocalDateTime fin = debut.plusHours(dureeHeures);
        String immat = CompteService.normaliser(immatriculation);

        // Libère d'abord les réservations EN_ATTENTE jamais payées (transaction courte et séparée)
        ConnexionBD.avec(conn -> reservationDAO.expirerAttentes(conn, minutesAttente));

        try {
            return ConnexionBD.enTransaction(conn -> {
                // 1. Verrou sur la place : les demandes concurrentes pour cette place attendent ici
                PlaceParking place = placeDAO.verrouiller(conn, idPlace);
                if (place == null) {
                    throw ErreurMetier.introuvable("PLACE_INTROUVABLE", "Place introuvable");
                }
                if (!place.estReservable()) {
                    throw ErreurMetier.regle("PLACE_INDISPONIBLE", "Cette place n'est pas proposée à la location");
                }

                // 2. Le véhicule doit appartenir au conducteur et être compatible avec la place
                Vehicule vehicule = vehiculeDAO.trouverParImmatriculation(conn, immat);
                if (vehicule == null || vehicule.getProprietaire().getIdUtilisateur() != conducteur.getIdUtilisateur()) {
                    throw ErreurMetier.introuvable("VEHICULE_INTROUVABLE", "Véhicule introuvable dans votre compte");
                }
                if (!vehicule.estCompatible(place)) {
                    throw ErreurMetier.regle("VEHICULE_INCOMPATIBLE",
                            "Un véhicule " + vehicule.getTypeVehicule() + " ne peut pas occuper une place " + place.getTypePlace());
                }

                // 3. Le loueur doit avoir ouvert la place sur tout le créneau
                List<Disponibilite> dispos = disponibiliteDAO.trouverParPlace(conn, idPlace);
                if (!Disponibilite.couvrent(dispos, debut, fin)) {
                    throw ErreurMetier.regle("HORS_DISPONIBILITE", "La place n'est pas ouverte sur tout ce créneau");
                }

                // 4. Créneau déjà pris ? (SELECT ... FOR UPDATE)
                if (!reservationDAO.verrouillerChevauchementsPlace(conn, idPlace, debut, fin).isEmpty()) {
                    throw conflitPlace(conn, idPlace);
                }
                // 5. Le véhicule est-il déjà réservé ailleurs sur ce créneau ?
                if (!reservationDAO.verrouillerChevauchementsVehicule(conn, immat, debut, fin).isEmpty()) {
                    throw ErreurMetier.conflit("VEHICULE_DEJA_RESERVE",
                            "Ce véhicule a déjà une réservation qui chevauche ce créneau", null);
                }

                // 6. Prix = tarif horaire x nombre d'heures (+ supplément si la place a été choisie), puis insertion EN_ATTENTE
                long prixCentimes = Conversion.versCentimes(place.getTarifHoraire()) * dureeHeures
                        + (choixPlace ? supplementChoixPlaceCentimes : 0);
                Reservation r = new Reservation(0, debut, fin, StatutReservation.EN_ATTENTE,
                        Conversion.versEuros(prixCentimes), conducteur, vehicule, place);
                reservationDAO.creer(conn, r);
                return reservationDAO.trouverParId(conn, r.getIdReservation());
            });
        } catch (DAOException e) {
            // 23P01 = contrainte d'exclusion, 40001 = conflit de sérialisation : quelqu'un a réservé en même temps
            if ("23P01".equals(e.getSqlState()) && e.getMessage().contains("excl_reservation_vehicule")) {
                throw ErreurMetier.conflit("VEHICULE_DEJA_RESERVE",
                        "Ce véhicule a déjà une réservation qui chevauche ce créneau", null);
            }
            if ("23P01".equals(e.getSqlState()) || "40001".equals(e.getSqlState())) {
                throw ConnexionBD.avec(conn -> conflitPlace(conn, idPlace));
            }
            throw e;
        }
    }

    /**
     * Paiement d'une réservation EN_ATTENTE via la banque simulée.
     * Accepté : CONFIRMEE + revenus du loueur. Refusé : ANNULEE, la place redevient libre.
     */
    public ResultatPaiement payer(Utilisateur conducteur, int idReservation, String modePaiement) {
        String mode = verifierModePaiement(modePaiement);
        ConnexionBD.avec(conn -> reservationDAO.expirerAttentes(conn, minutesAttente));

        return ConnexionBD.enTransaction(conn -> {
            Reservation r = reservationAMoi(conn, conducteur, idReservation, true);
            if (r.getStatut() != StatutReservation.EN_ATTENTE) {
                throw ErreurMetier.conflit("STATUT_INVALIDE",
                        "Cette réservation ne peut pas être payée (statut " + r.getStatut() + ", délai de paiement dépassé ?)",
                        Map.of("statut", r.getStatut().name()));
            }

            long montant = Conversion.versCentimes(r.getPrixTotal());
            boolean accepte = banque.autoriser(montant, mode);
            if (accepte) {
                Paiement paiement = new Paiement(0, r.getPrixTotal(), null, mode, r);
                paiement.effectuer();
                paiementDAO.creer(conn, paiement);
                reservationDAO.changerStatut(conn, idReservation, StatutReservation.CONFIRMEE);
                utilisateurDAO.ajouterRevenus(conn, r.getPlace().getLoueur().getIdUtilisateur(), r.getPrixTotal());
            } else {
                reservationDAO.changerStatut(conn, idReservation, StatutReservation.ANNULEE);
            }
            return new ResultatPaiement(accepte, reservationDAO.trouverParId(conn, idReservation));
        });
    }

    /**
     * DÉMO UNIQUEMENT (clé demo.reservationSansPaiement) : confirme une réservation EN_ATTENTE sans passer par la
     * banque. Aucun paiement n'est enregistré et le loueur n'est pas crédité, puisqu'aucun argent n'a circulé.
     */
    public Reservation confirmerSansPaiement(Utilisateur conducteur, int idReservation) {
        ConnexionBD.avec(conn -> reservationDAO.expirerAttentes(conn, minutesAttente));
        return ConnexionBD.enTransaction(conn -> {
            Reservation r = reservationAMoi(conn, conducteur, idReservation, true);
            if (r.getStatut() != StatutReservation.EN_ATTENTE) {
                throw ErreurMetier.conflit("STATUT_INVALIDE",
                        "Cette réservation ne peut pas être confirmée (statut " + r.getStatut() + ")",
                        Map.of("statut", r.getStatut().name()));
            }
            reservationDAO.changerStatut(conn, idReservation, StatutReservation.CONFIRMEE);
            return reservationDAO.trouverParId(conn, idReservation);
        });
    }

    /** Annulation par le conducteur, possible tant que le créneau n'a pas commencé. Remboursement si payée. */
    public Reservation annuler(Utilisateur conducteur, int idReservation) {
        return ConnexionBD.enTransaction(conn -> annulerVerrouillee(conn, reservationAMoi(conn, conducteur, idReservation, true)));
    }

    /** Annulation par un administrateur (n'importe quelle réservation), mêmes règles que pour le conducteur. */
    public Reservation annulerParAdmin(int idReservation) {
        return ConnexionBD.enTransaction(conn -> {
            Reservation r = reservationDAO.verrouiller(conn, idReservation);
            if (r == null) {
                throw ErreurMetier.introuvable("RESERVATION_INTROUVABLE", "Réservation introuvable");
            }
            return annulerVerrouillee(conn, r);
        });
    }

    /** Toutes les réservations de la plateforme (administration), statuts mis à jour avant la lecture. */
    public Page<Reservation> toutesLesReservations(StatutReservation statut, int page, int taille) {
        return ConnexionBD.avec(conn -> {
            reservationDAO.expirerAttentes(conn, minutesAttente);
            reservationDAO.marquerTerminees(conn);
            List<Reservation> elements = reservationDAO.lister(conn, statut, taille, (page - 1) * taille);
            return new Page<>(elements, page, taille, reservationDAO.compter(conn, statut));
        });
    }

    private Reservation annulerVerrouillee(Connection conn, Reservation r) throws SQLException {
        int idReservation = r.getIdReservation();
        if (!r.getStatut().estActive()) {
            throw ErreurMetier.conflit("ANNULATION_IMPOSSIBLE",
                    "Cette réservation est déjà " + r.getStatut(), Map.of("statut", r.getStatut().name()));
        }
        if (!r.getDateDebut().isAfter(Conversion.maintenant())) {
            throw ErreurMetier.regle("ANNULATION_IMPOSSIBLE", "Le créneau a déjà commencé");
        }
        if (r.getStatut() == StatutReservation.CONFIRMEE && r.getPaiement() != null) {
            r.getPaiement().rembourser();
            utilisateurDAO.ajouterRevenus(conn, r.getPlace().getLoueur().getIdUtilisateur(), -r.getPrixTotal());
        }
        reservationDAO.changerStatut(conn, idReservation, StatutReservation.ANNULEE);
        return reservationDAO.trouverParId(conn, idReservation);
    }

    public Reservation trouver(Utilisateur conducteur, int idReservation) {
        return ConnexionBD.avec(conn -> reservationAMoi(conn, conducteur, idReservation, false));
    }

    public Page<Reservation> mesReservations(Utilisateur conducteur, StatutReservation statut, int page, int taille) {
        return ConnexionBD.avec(conn -> {
            reservationDAO.expirerAttentes(conn, minutesAttente);
            reservationDAO.marquerTerminees(conn);
            int id = conducteur.getIdUtilisateur();
            List<Reservation> elements = reservationDAO.trouverParUtilisateur(conn, id, statut, taille, (page - 1) * taille);
            return new Page<>(elements, page, taille, reservationDAO.compterParUtilisateur(conn, id, statut));
        });
    }

    public int getMinutesAttente() {
        return minutesAttente;
    }

    // --- Outils internes ---

    private Reservation reservationAMoi(Connection conn, Utilisateur u, int id, boolean verrou) throws SQLException {
        Reservation r = verrou ? reservationDAO.verrouiller(conn, id) : reservationDAO.trouverParId(conn, id);
        if (r == null || r.getConducteur().getIdUtilisateur() != u.getIdUtilisateur()) {
            throw ErreurMetier.introuvable("RESERVATION_INTROUVABLE", "Réservation introuvable");
        }
        return r;
    }

    /** Erreur 409 qui renvoie l'état à jour de la place (créneaux déjà pris) pour que le front se rafraîchisse. */
    private ErreurMetier conflitPlace(Connection conn, int idPlace) throws SQLException {
        List<Map<String, Object>> occupes = new ArrayList<>();
        for (Reservation r : reservationDAO.creneauxOccupes(conn, idPlace, Conversion.maintenant())) {
            occupes.add(Map.of("debut", Conversion.versOffset(r.getDateDebut()), "fin", Conversion.versOffset(r.getDateFin())));
        }
        return ErreurMetier.conflit("PLACE_DEJA_RESERVEE", "Cette place vient d'être réservée sur ce créneau",
                Map.of("placeId", idPlace, "creneauxOccupes", occupes));
    }

    private static String verifierModePaiement(String mode) {
        try {
            return ModePaiement.valueOf(mode.trim().toUpperCase()).name();
        } catch (RuntimeException e) {
            throw ErreurMetier.invalide("MODE_PAIEMENT_INVALIDE", "Mode de paiement accepté : CARTE_BANCAIRE, PAYPAL, APPLE_PAY, GOOGLE_PAY");
        }
    }
}
