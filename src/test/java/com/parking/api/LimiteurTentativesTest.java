package com.parking.api;

import com.parking.service.ErreurMetier;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class LimiteurTentativesTest {

    /** Horloge réglable à la main. */
    private static final class Horloge extends Clock {
        private Instant maintenant = Instant.parse("2026-12-01T10:00:00Z");

        void avancer(Duration d) {
            maintenant = maintenant.plus(d);
        }

        @Override
        public Instant instant() {
            return maintenant;
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    @Test
    void bloqueAuMaximumPuisLibereApresLaFenetre() {
        Horloge h = new Horloge();
        LimiteurTentatives l = new LimiteurTentatives(3, Duration.ofMinutes(15), h);
        for (int i = 0; i < 3; i++) {
            l.verifier("a");
            l.enregistrer("a");
        }
        ErreurMetier e = assertThrows(ErreurMetier.class, () -> l.verifier("a"));
        assertEquals(429, e.getStatutHttp());
        assertEquals("TROP_DE_TENTATIVES", e.getCode());
        assertDoesNotThrow(() -> l.verifier("b"), "Une autre clé n'est pas bloquée");

        h.avancer(Duration.ofMinutes(15).plusSeconds(1));
        assertDoesNotThrow(() -> l.verifier("a"), "Les essais sortis de la fenêtre ne comptent plus");
    }

    @Test
    void fenetreGlissanteEtReinitialisation() {
        Horloge h = new Horloge();
        LimiteurTentatives l = new LimiteurTentatives(2, Duration.ofMinutes(10), h);
        l.enregistrer("a");
        h.avancer(Duration.ofMinutes(6));
        l.enregistrer("a");
        assertThrows(ErreurMetier.class, () -> l.verifier("a"));
        h.avancer(Duration.ofMinutes(5)); // le premier essai a plus de 10 min
        assertDoesNotThrow(() -> l.verifier("a"));

        l.enregistrer("a");
        assertThrows(ErreurMetier.class, () -> l.verifier("a"));
        l.reinitialiser("a");
        assertDoesNotThrow(() -> l.verifier("a"));
    }
}
