package com.parking.service;

import com.parking.modele.parking.PlaceParking;
import com.parking.modele.parking.TypePlace;
import com.parking.modele.reservation.Reservation;
import com.parking.modele.reservation.StatutReservation;
import com.parking.modele.utilisateur.TypeVehicule;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.modele.utilisateur.Vehicule;

import java.time.LocalDateTime;

public class ReservationServiceTest {

    public static void main(String[] args) {
        testCalculPrixEtDuree();
        testCompatibiliteVehicule();
        System.out.println("Tous les tests de ReservationServiceTest ont réussi !");
    }

    public static void testCalculPrixEtDuree() {
        PlaceParking place = new PlaceParking(1, "A1", TypePlace.STANDARD, 3.50, true, null, null);
        assert place.calculerPrix(4) == 14.0 : "Calcul du prix incorrect";

        LocalDateTime debut = LocalDateTime.of(2026, 11, 3, 10, 0);
        LocalDateTime fin = LocalDateTime.of(2026, 11, 3, 14, 0);

        Reservation r = new Reservation(1, debut, fin, StatutReservation.EN_ATTENTE, 14.0, null, null, place);
        assert r.calculerDuree() == 4 : "Calcul de la durée incorrect";
        r.confirmer();
        assert r.getStatut() == StatutReservation.CONFIRMEE : "Confirmation du statut incorrecte";
    }

    public static void testCompatibiliteVehicule() {
        Vehicule vThermique = new Vehicule("AA-123-BB", "Peugeot", "208", TypeVehicule.THERMIQUE, null);
        Vehicule vElectrique = new Vehicule("EE-456-EE", "Tesla", "Model 3", TypeVehicule.ELECTRIQUE, null);
        Vehicule vCamion = new Vehicule("CC-789-CC", "Renault", "Truck", TypeVehicule.CAMION, null);

        PlaceParking pStandard = new PlaceParking(1, "1", TypePlace.STANDARD, 2.0, true, null, null);
        PlaceParking pElec = new PlaceParking(2, "2", TypePlace.ELECTRIQUE, 4.0, true, null, null);
        PlaceParking pCamion = new PlaceParking(3, "3", TypePlace.CAMION, 8.0, true, null, null);

        assert vThermique.estCompatible(pStandard) : "Thermique doit être compatible avec Standard";
        assert !vThermique.estCompatible(pElec) : "Thermique ne doit pas être compatible avec Electrique";
        assert !vThermique.estCompatible(pCamion) : "Thermique ne doit pas être compatible avec Camion";

        assert vElectrique.estCompatible(pStandard) : "Electrique peut se garer sur Standard sans recharge";
        assert vElectrique.estCompatible(pElec) : "Electrique est compatible avec Electrique";
        assert !vElectrique.estCompatible(pCamion) : "Electrique ne peut pas se garer sur place Camion";

        assert !vCamion.estCompatible(pStandard) : "Camion ne peut pas se garer sur Standard";
        assert !vCamion.estCompatible(pElec) : "Camion ne peut pas se garer sur Electrique";
        assert vCamion.estCompatible(pCamion) : "Camion est compatible avec Camion";
    }
}
