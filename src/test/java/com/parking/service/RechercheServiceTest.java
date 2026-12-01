package com.parking.service;

import com.parking.modele.parking.Parking;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RechercheServiceTest {
    private final Parking gare = new Parking(1, "Parking Gare", "Place de la Gare, 59300 Valenciennes", 50.36, 3.52);
    private final Parking hotel = new Parking(2, "Hôtel de ville", "Place d'Armes, 59300 Valenciennes", 50.36, 3.52);

    @Test
    void zoneVideOuAbsenteAccepteTout() {
        assertTrue(RechercheService.correspondZone(gare, null));
        assertTrue(RechercheService.correspondZone(gare, "  "));
    }

    @Test
    void tousLesMotsDoiventApparaitreDansLeNomOuLAdresse() {
        assertTrue(RechercheService.correspondZone(gare, "Gare de Valenciennes"), "mots dans le désordre, petits mots ignorés");
        assertTrue(RechercheService.correspondZone(gare, "valenciennes"));
        assertTrue(RechercheService.correspondZone(gare, "59300"));
        assertFalse(RechercheService.correspondZone(hotel, "Gare de Valenciennes"), "« gare » n'apparaît pas");
        assertFalse(RechercheService.correspondZone(gare, "Lille"));
    }

    @Test
    void accentsEtMajusculesIgnores() {
        assertTrue(RechercheService.correspondZone(hotel, "HOTEL DE VILLE"));
        assertTrue(RechercheService.correspondZone(hotel, "hôtel, place d’armes"));
    }
}
