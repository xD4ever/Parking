package com.parking.service;

import java.util.Random;

/**
 * Système bancaire simulé (acteur « Banque » du cahier des charges).
 * Mode ACCEPTER : tout est accepté ; REFUSER : tout est refusé ; ALEATOIRE : 80 % d'acceptation.
 * Responsable : Mohamed
 */
public class BanqueSimulee {
    public enum Mode { ACCEPTER, REFUSER, ALEATOIRE }

    private volatile Mode mode;
    private final Random hasard = new Random();

    public BanqueSimulee(Mode mode) {
        this.mode = mode;
    }

    /** Demande à la banque d'autoriser un paiement. */
    public boolean autoriser(long montantCentimes, String modePaiement) {
        if (montantCentimes < 0 || modePaiement == null) {
            return false;
        }
        switch (mode) {
            case ACCEPTER:
                return true;
            case REFUSER:
                return false;
            default:
                return hasard.nextInt(100) < 80;
        }
    }

    public Mode getMode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }
}
