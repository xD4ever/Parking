package com.parking.api;

import com.parking.service.ErreurMetier;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limite le nombre d'essais sur une fenêtre glissante (protection contre les attaques par force brute).
 * Exemple : 5 connexions ratées par email en 15 minutes. Au-delà, la clé est bloquée jusqu'à ce que
 * les essais les plus anciens sortent de la fenêtre ; l'API répond alors 429 TROP_DE_TENTATIVES.
 * Les compteurs sont en mémoire : ils repartent de zéro au redémarrage de l'API (suffisant pour une seule instance).
 */
public class LimiteurTentatives {
    private final int maximum;
    private final Duration fenetre;
    private final Clock horloge;
    private final Map<String, Deque<Instant>> essais = new ConcurrentHashMap<>();

    public LimiteurTentatives(int maximum, Duration fenetre) {
        this(maximum, fenetre, Clock.systemUTC());
    }

    LimiteurTentatives(int maximum, Duration fenetre, Clock horloge) {
        this.maximum = maximum;
        this.fenetre = fenetre;
        this.horloge = horloge;
    }

    /** Lève une erreur 429 si la clé a déjà atteint le maximum d'essais dans la fenêtre. */
    public void verifier(String cle) {
        Deque<Instant> liste = essais.get(cle);
        if (liste == null) {
            return;
        }
        synchronized (liste) {
            purger(liste);
            if (liste.size() >= maximum) {
                long secondes = Math.max(1, Duration.between(horloge.instant(), liste.peekFirst().plus(fenetre)).toSeconds());
                long minutes = (secondes + 59) / 60;
                throw new ErreurMetier(429, "TROP_DE_TENTATIVES",
                        "Trop de tentatives. Réessaie dans " + minutes + " minute" + (minutes > 1 ? "s" : "") + ".",
                        Map.of("reessayerDansSecondes", secondes));
            }
        }
    }

    /** Compte un essai (une connexion ratée, une inscription...). */
    public void enregistrer(String cle) {
        Deque<Instant> liste = essais.computeIfAbsent(cle, k -> new ArrayDeque<>());
        synchronized (liste) {
            purger(liste);
            liste.addLast(horloge.instant());
        }
        if (essais.size() > 10_000) {
            nettoyer();
        }
    }

    /** Oublie les essais d'une clé (après une connexion réussie). */
    public void reinitialiser(String cle) {
        essais.remove(cle);
    }

    private void purger(Deque<Instant> liste) {
        Instant limite = horloge.instant().minus(fenetre);
        while (!liste.isEmpty() && !liste.peekFirst().isAfter(limite)) {
            liste.removeFirst();
        }
    }

    /** Retire les clés sans essai récent, pour que la mémoire ne grossisse pas indéfiniment. */
    private void nettoyer() {
        essais.entrySet().removeIf(e -> {
            synchronized (e.getValue()) {
                purger(e.getValue());
                return e.getValue().isEmpty();
            }
        });
    }
}
