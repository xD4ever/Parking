package com.parking.service;

import com.parking.dao.DisponibiliteDAO;
import com.parking.dao.ParkingDAO;
import com.parking.dao.PlaceParkingDAO;
import com.parking.dao.ReservationDAO;
import com.parking.modele.parking.Disponibilite;
import com.parking.modele.parking.Parking;
import com.parking.modele.parking.PlaceParking;
import com.parking.modele.reservation.Reservation;
import com.parking.modele.reservation.StatutReservation;
import com.parking.modele.utilisateur.TypeVehicule;
import com.parking.modele.utilisateur.Vehicule;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Responsable : Mohamed
public class RechercheService {
    private final ParkingDAO parkingDAO;
    private final PlaceParkingDAO placeParkingDAO;
    private final DisponibiliteDAO disponibiliteDAO;
    private final ReservationDAO reservationDAO;

    public RechercheService() {
        this.parkingDAO = new ParkingDAO();
        this.placeParkingDAO = new PlaceParkingDAO();
        this.disponibiliteDAO = new DisponibiliteDAO();
        this.reservationDAO = new ReservationDAO();
    }

    public RechercheService(ParkingDAO parkingDAO, PlaceParkingDAO placeParkingDAO, DisponibiliteDAO disponibiliteDAO, ReservationDAO reservationDAO) {
        this.parkingDAO = parkingDAO;
        this.placeParkingDAO = placeParkingDAO;
        this.disponibiliteDAO = disponibiliteDAO;
        this.reservationDAO = reservationDAO;
    }

    public List<PlaceParking> chercherPlacesLibres(String zone, LocalDateTime dateDebut, int dureeHeures, TypeVehicule typeVehicule) {
        List<PlaceParking> placesLibres = new ArrayList<>();
        if (dateDebut == null || dureeHeures <= 0) {
            return placesLibres;
        }

        LocalDateTime dateFin = dateDebut.plusHours(dureeHeures);
        List<PlaceParking> toutesPlaces = placeParkingDAO.trouverToutes();

        Vehicule fakeVehicule = new Vehicule();
        fakeVehicule.setTypeVehicule(typeVehicule);

        for (PlaceParking place : toutesPlaces) {
            if (!place.isActif()) {
                continue;
            }

            // Filtrer par zone / adresse du parking si spécifiée
            if (zone != null && !zone.trim().isEmpty() && place.getParking() != null) {
                Parking parking = parkingDAO.trouverParId(place.getParking().getIdParking());
                if (parking != null) {
                    place.setParking(parking);
                    String adresse = parking.getAdresse() != null ? parking.getAdresse().toLowerCase() : "";
                    String nom = parking.getNom() != null ? parking.getNom().toLowerCase() : "";
                    String query = zone.toLowerCase();
                    if (!adresse.contains(query) && !nom.contains(query)) {
                        continue;
                    }
                }
            }

            // Vérifier la compatibilité du véhicule avec la place (Table 2)
            if (typeVehicule != null && !fakeVehicule.estCompatible(place)) {
                continue;
            }

            // Vérifier que la place est ouverte sur ce créneau (dans Disponibilite)
            List<Disponibilite> dispos = disponibiliteDAO.trouverParPlace(place.getIdPlace());
            boolean estDansDispo = false;
            for (Disponibilite d : dispos) {
                if ((d.getDateDebut().isBefore(dateDebut) || d.getDateDebut().isEqual(dateDebut)) &&
                    (d.getDateFin().isAfter(dateFin) || d.getDateFin().isEqual(dateFin))) {
                    estDansDispo = true;
                    break;
                }
            }
            if (!estDansDispo && !dispos.isEmpty()) {
                continue;
            }

            // Vérifier qu'il n'y a pas de réservation conflictuelle
            List<Reservation> reservations = reservationDAO.trouverParPlace(place.getIdPlace());
            boolean conflit = false;
            for (Reservation r : reservations) {
                if (r.getStatut() != StatutReservation.ANNULEE) {
                    if (dateDebut.isBefore(r.getDateFin()) && dateFin.isAfter(r.getDateDebut())) {
                        conflit = true;
                        break;
                    }
                }
            }

            if (!conflit) {
                place.setDisponibilites(dispos);
                placesLibres.add(place);
            }
        }

        return placesLibres;
    }
}
