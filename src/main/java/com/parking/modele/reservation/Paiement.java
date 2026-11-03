package com.parking.modele.reservation;

import java.time.LocalDateTime;

// Responsable : Mohamed
public class Paiement {
    private int idPaiement;
    private double montant;
    private LocalDateTime datePaiement;
    private String modePaiement;
    private Reservation reservation;

    public Paiement() {
        this.datePaiement = LocalDateTime.now();
    }

    public Paiement(int idPaiement, double montant, LocalDateTime datePaiement, String modePaiement, Reservation reservation) {
        this.idPaiement = idPaiement;
        this.montant = montant;
        this.datePaiement = datePaiement != null ? datePaiement : LocalDateTime.now();
        this.modePaiement = modePaiement;
        this.reservation = reservation;
    }

    public boolean effectuer() {
        if (this.montant > 0 && this.modePaiement != null && !this.modePaiement.isEmpty()) {
            this.datePaiement = LocalDateTime.now();
            return true;
        }
        return false;
    }

    public boolean rembourser() {
        if (this.montant > 0) {
            return true;
        }
        return false;
    }

    // Getters et Setters
    public int getIdPaiement() {
        return idPaiement;
    }

    public void setIdPaiement(int idPaiement) {
        this.idPaiement = idPaiement;
    }

    public double getMontant() {
        return montant;
    }

    public void setMontant(double montant) {
        this.montant = montant;
    }

    public LocalDateTime getDatePaiement() {
        return datePaiement;
    }

    public void setDatePaiement(LocalDateTime datePaiement) {
        this.datePaiement = datePaiement;
    }

    public String getModePaiement() {
        return modePaiement;
    }

    public void setModePaiement(String modePaiement) {
        this.modePaiement = modePaiement;
    }

    public Reservation getReservation() {
        return reservation;
    }

    public void setReservation(Reservation reservation) {
        this.reservation = reservation;
    }
}
