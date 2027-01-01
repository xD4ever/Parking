package com.parking.api.dto;

import com.parking.modele.parking.Disponibilite;
import com.parking.modele.parking.Parking;
import com.parking.modele.parking.PlaceParking;
import com.parking.modele.reservation.Paiement;
import com.parking.modele.reservation.Reservation;
import com.parking.modele.reservation.StatutReservation;
import com.parking.modele.utilisateur.Loueur;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.modele.utilisateur.Vehicule;
import com.parking.util.Conversion;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * Objets JSON renvoyés au front + conversion depuis les modèles.
 * Règles : clés camelCase, dates ISO 8601 avec décalage, montants en centimes, énumérations en MAJUSCULES.
 */
public final class ReponsesDto {
    private ReponsesDto() {
    }

    public record Erreur(String code, String message, Map<String, Object> details) {
    }

    // ---------- Utilisateur ----------

    public record UtilisateurDto(int id, String nom, String prenom, String email, String telephone, String role,
                                 OffsetDateTime dateInscription, long revenusTotauxCentimes) {
        public static UtilisateurDto depuis(Utilisateur u) {
            long revenus = u instanceof Loueur ? Conversion.versCentimes(((Loueur) u).getRevenusTotaux()) : 0;
            return new UtilisateurDto(u.getIdUtilisateur(), u.getNom(), u.getPrenom(), u.getEmail(), u.getTelephone(),
                    u.getRole(), Conversion.versOffset(u.getDateInscription()), revenus);
        }
    }

    public record Authentification(String token, OffsetDateTime expireLe, UtilisateurDto utilisateur) {
    }

    public record VehiculeDto(String immatriculation, String marque, String modele, String typeVehicule) {
        public static VehiculeDto depuis(Vehicule v) {
            return new VehiculeDto(v.getImmatriculation(), v.getMarque(), v.getModele(), v.getTypeVehicule().name());
        }
    }

    // ---------- Parkings et places ----------

    public record ParkingDto(int id, String nom, String adresse, double latitude, double longitude) {
        public static ParkingDto depuis(Parking p) {
            return new ParkingDto(p.getIdParking(), p.getNom(), p.getAdresse(), p.getLatitude(), p.getLongitude());
        }
    }

    public record PlaceDto(int id, String numero, String typePlace, long tarifHoraireCentimes, boolean actif,
                           String statutValidation, ParkingDto parking, OffsetDateTime misAJourLe) {
        public static PlaceDto depuis(PlaceParking p) {
            return new PlaceDto(p.getIdPlace(), p.getNumero(), p.getTypePlace().name(),
                    Conversion.versCentimes(p.getTarifHoraire()), p.isActif(), p.getStatutValidation().name(),
                    ParkingDto.depuis(p.getParking()), Conversion.versOffset(p.getMisAJourLe()));
        }
    }

    public record DisponibiliteDto(int id, OffsetDateTime debut, OffsetDateTime fin, boolean recurrente) {
        public static DisponibiliteDto depuis(Disponibilite d) {
            return new DisponibiliteDto(d.getIdDisponibilite(), Conversion.versOffset(d.getDateDebut()),
                    Conversion.versOffset(d.getDateFin()), d.isRecurrente());
        }
    }

    public record CreneauDto(OffsetDateTime debut, OffsetDateTime fin) {
        public static CreneauDto depuis(Reservation r) {
            return new CreneauDto(Conversion.versOffset(r.getDateDebut()), Conversion.versOffset(r.getDateFin()));
        }
    }

    /** Détail d'une place : à recharger juste avant le paiement pour avoir l'état frais. */
    public record PlaceDetailDto(PlaceDto place, List<DisponibiliteDto> disponibilites, List<CreneauDto> creneauxOccupes) {
    }

    public record ResultatRechercheDto(PlaceDto place, Integer distanceMetres, long prixTotalCentimes, boolean rechargeDisponible) {
    }

    public record ParkingDetailDto(ParkingDto parking, List<PlaceDto> places) {
    }

    /** Un parking dans les résultats : places libres et compatibles, et la place attribuée si on y réserve. */
    public record ParkingResultatDto(ParkingDto parking, Integer distanceMetres, int placesLibres, PlaceDto placeAttribuee,
                                     long tarifHoraireCentimes, long prixTotalCentimes, boolean rechargeDisponible) {
    }

    /** Une place d'un parking sur le créneau demandé (plan du parking). */
    public record EtatPlaceDto(int id, String numero, String typePlace, long tarifHoraireCentimes, boolean libre, boolean compatible) {
    }

    /**
     * Places d'un parking sur un créneau. placeAttribuee / prixTotalCentimes : réservation sans choix de place
     * (null si aucune place ne convient) ; supplementChoixPlaceCentimes : à ajouter pour choisir sa place.
     */
    public record DisponibiliteParkingDto(ParkingDto parking, List<EtatPlaceDto> places, int placesLibres,
                                          PlaceDto placeAttribuee, Long prixTotalCentimes, boolean rechargeDisponible,
                                          long supplementChoixPlaceCentimes) {
    }

    public record PlaceLoueurDto(PlaceDto place, List<DisponibiliteDto> disponibilites) {
    }

    public record RevenusDto(long totalCentimes, long ceMoisCentimes, int reservationsAVenir, List<RevenuMoisDto> parMois) {
    }

    public record RevenuMoisDto(String mois, long montantCentimes) {
    }

    // ---------- Réservations ----------

    public record PlaceResumeDto(int id, String numero, String typePlace, int parkingId, String parkingNom, String adresse) {
    }

    public record PaiementDto(int id, long montantCentimes, OffsetDateTime datePaiement, String modePaiement) {
        public static PaiementDto depuis(Paiement p) {
            return p == null ? null : new PaiementDto(p.getIdPaiement(), Conversion.versCentimes(p.getMontant()),
                    Conversion.versOffset(p.getDatePaiement()), p.getModePaiement());
        }
    }

    /** expireLe : pour une réservation EN_ATTENTE, heure limite de paiement (sinon null). */
    public record ReservationDto(int id, String statut, OffsetDateTime debut, OffsetDateTime fin, long dureeHeures,
                                 long prixTotalCentimes, PlaceResumeDto place, VehiculeDto vehicule, PaiementDto paiement,
                                 OffsetDateTime expireLe, OffsetDateTime misAJourLe) {
        public static ReservationDto depuis(Reservation r, int minutesAttente) {
            PlaceParking p = r.getPlace();
            PlaceResumeDto place = new PlaceResumeDto(p.getIdPlace(), p.getNumero(), p.getTypePlace().name(),
                    p.getParking().getIdParking(), p.getParking().getNom(), p.getParking().getAdresse());
            OffsetDateTime expire = r.getStatut() == StatutReservation.EN_ATTENTE && r.getCreeLe() != null
                    ? Conversion.versOffset(r.getCreeLe().plusMinutes(minutesAttente)) : null;
            return new ReservationDto(r.getIdReservation(), r.getStatut().name(),
                    Conversion.versOffset(r.getDateDebut()), Conversion.versOffset(r.getDateFin()), r.calculerDuree(),
                    Conversion.versCentimes(r.getPrixTotal()), place, VehiculeDto.depuis(r.getVehicule()),
                    PaiementDto.depuis(r.getPaiement()), expire, Conversion.versOffset(r.getMisAJourLe()));
        }
    }

    /** Réservation vue par l'administrateur : la réservation et le conducteur qui l'a faite. */
    public record ReservationAdminDto(int id, String statut, OffsetDateTime debut, OffsetDateTime fin, long dureeHeures,
                                      long prixTotalCentimes, PlaceResumeDto place, VehiculeDto vehicule,
                                      PaiementDto paiement, ConducteurDto conducteur) {
        public static ReservationAdminDto depuis(Reservation r, int minutesAttente) {
            ReservationDto d = ReservationDto.depuis(r, minutesAttente);
            Utilisateur c = r.getConducteur();
            return new ReservationAdminDto(d.id(), d.statut(), d.debut(), d.fin(), d.dureeHeures(), d.prixTotalCentimes(),
                    d.place(), d.vehicule(), d.paiement(),
                    new ConducteurDto(c.getIdUtilisateur(), c.getNom(), c.getPrenom(), c.getEmail()));
        }
    }

    public record ConducteurDto(int id, String nom, String prenom, String email) {
    }
}
