package com.parking.modele;

import com.parking.modele.parking.Disponibilite;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DisponibiliteTest {
    private static final LocalDateTime LUNDI_8H = LocalDateTime.of(2026, 11, 16, 8, 0);

    private static Disponibilite creneau(LocalDateTime debut, int heures, boolean recurrente) {
        return new Disponibilite(1, debut, debut.plusHours(heures), recurrente, null);
    }

    @Test
    void creneauSimpleCouvreUneReservationIncluse() {
        Disponibilite d = creneau(LUNDI_8H, 10, false); // 8h-18h
        assertTrue(d.couvre(LUNDI_8H.plusHours(1), LUNDI_8H.plusHours(4)));
        assertTrue(d.couvre(LUNDI_8H, LUNDI_8H.plusHours(10)));
        assertFalse(d.couvre(LUNDI_8H.plusHours(8), LUNDI_8H.plusHours(11)), "dépasse la fin");
        assertFalse(d.couvre(LUNDI_8H.minusHours(1), LUNDI_8H.plusHours(1)), "commence avant");
    }

    @Test
    void creneauRecurrentSeRepeteChaqueSemaine() {
        Disponibilite d = creneau(LUNDI_8H, 4, true); // tous les lundis 8h-12h
        assertTrue(d.couvre(LUNDI_8H.plusWeeks(3).plusHours(1), LUNDI_8H.plusWeeks(3).plusHours(3)));
        assertFalse(d.couvre(LUNDI_8H.plusDays(1), LUNDI_8H.plusDays(1).plusHours(2)), "mardi fermé");
        assertFalse(d.couvre(LUNDI_8H.minusWeeks(1), LUNDI_8H.minusWeeks(1).plusHours(1)), "avant le premier lundi");
    }

    @Test
    void plusieursCreneauxColles() {
        // 8h-10h + 10h-12h couvrent ensemble une réservation 9h-11h
        List<Disponibilite> dispos = List.of(creneau(LUNDI_8H, 2, false), creneau(LUNDI_8H.plusHours(2), 2, false));
        assertTrue(Disponibilite.couvrent(dispos, LUNDI_8H.plusHours(1), LUNDI_8H.plusHours(3)));
        // trou entre 10h et 11h
        List<Disponibilite> avecTrou = List.of(creneau(LUNDI_8H, 2, false), creneau(LUNDI_8H.plusHours(3), 2, false));
        assertFalse(Disponibilite.couvrent(avecTrou, LUNDI_8H.plusHours(1), LUNDI_8H.plusHours(4)));
    }

    @Test
    void aucunCreneauNeCouvreRien() {
        assertFalse(Disponibilite.couvrent(List.of(), LUNDI_8H, LUNDI_8H.plusHours(1)));
    }
}
