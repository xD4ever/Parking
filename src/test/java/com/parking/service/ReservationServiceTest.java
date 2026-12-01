package com.parking.service;

import com.parking.modele.parking.PlaceParking;
import com.parking.modele.parking.TypePlace;
import com.parking.modele.reservation.Reservation;
import com.parking.modele.reservation.StatutReservation;
import com.parking.modele.utilisateur.TypeVehicule;
import com.parking.modele.utilisateur.Vehicule;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReservationServiceTest {

    @Test
    void testCalculPrixEtDuree() {
        PlaceParking place = new PlaceParking(1, "A1", TypePlace.STANDARD, 3.50, true, null, null);
        assertEquals(14.0, place.calculerPrix(4), "Calcul du prix incorrect");

        LocalDateTime debut = LocalDateTime.of(2026, 11, 3, 10, 0);
        LocalDateTime fin = LocalDateTime.of(2026, 11, 3, 14, 0);

        Reservation r = new Reservation(1, debut, fin, StatutReservation.EN_ATTENTE, 14.0, null, null, place);
        assertEquals(4, r.calculerDuree(), "Calcul de la durée incorrect");
        r.confirmer();
        assertEquals(StatutReservation.CONFIRMEE, r.getStatut(), "Confirmation du statut incorrecte");
    }

    @Test
    void testCompatibiliteVehicule() {
        Vehicule vThermique = new Vehicule("AA-123-BB", "Peugeot", "208", TypeVehicule.THERMIQUE, null);
        Vehicule vElectrique = new Vehicule("EE-456-EE", "Tesla", "Model 3", TypeVehicule.ELECTRIQUE, null);
        Vehicule vCamion = new Vehicule("CC-789-CC", "Renault", "Truck", TypeVehicule.CAMION, null);

        PlaceParking pStandard = new PlaceParking(1, "1", TypePlace.STANDARD, 2.0, true, null, null);
        PlaceParking pElec = new PlaceParking(2, "2", TypePlace.ELECTRIQUE, 4.0, true, null, null);
        PlaceParking pCamion = new PlaceParking(3, "3", TypePlace.CAMION, 8.0, true, null, null);

        assertTrue(vThermique.estCompatible(pStandard), "Thermique doit être compatible avec Standard");
        assertFalse(vThermique.estCompatible(pElec), "Thermique ne doit pas être compatible avec Electrique");
        assertFalse(vThermique.estCompatible(pCamion), "Thermique ne doit pas être compatible avec Camion");

        assertTrue(vElectrique.estCompatible(pStandard), "Electrique peut se garer sur Standard sans recharge");
        assertTrue(vElectrique.estCompatible(pElec), "Electrique est compatible avec Electrique");
        assertFalse(vElectrique.estCompatible(pCamion), "Electrique ne peut pas se garer sur place Camion");

        assertFalse(vCamion.estCompatible(pStandard), "Camion ne peut pas se garer sur Standard");
        assertFalse(vCamion.estCompatible(pElec), "Camion ne peut pas se garer sur Electrique");
        assertTrue(vCamion.estCompatible(pCamion), "Camion est compatible avec Camion");
    }

    @Test
    void testTypesCompatibles() {
        assertEquals(List.of(TypePlace.STANDARD), Vehicule.typesCompatibles(TypeVehicule.NORMALE), "Normale : places standard uniquement");
        assertEquals(List.of(TypePlace.STANDARD), Vehicule.typesCompatibles(TypeVehicule.THERMIQUE));
        assertEquals(List.of(TypePlace.STANDARD, TypePlace.ELECTRIQUE), Vehicule.typesCompatibles(TypeVehicule.ELECTRIQUE));
        assertEquals(List.of(TypePlace.CAMION), Vehicule.typesCompatibles(TypeVehicule.CAMION));
    }

    @Test
    void testBanqueSimulee() {
        assertTrue(new BanqueSimulee(BanqueSimulee.Mode.ACCEPTER).autoriser(750, "CARTE_BANCAIRE"));
        assertFalse(new BanqueSimulee(BanqueSimulee.Mode.REFUSER).autoriser(750, "CARTE_BANCAIRE"));
    }

    @Test
    void testDistanceHaversine() {
        // Valenciennes -> Lille : environ 46 km à vol d'oiseau
        double km = RechercheService.distanceKm(50.3570, 3.5235, 50.6292, 3.0573);
        assertEquals(46, km, 3);
    }
}
