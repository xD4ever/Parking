package com.parking.modele.reservation;

import com.parking.modele.parking.PlaceParking;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.modele.utilisateur.Vehicule;

import java.time.Duration;
import java.time.LocalDateTime;

// Responsable : Mohamed
public class Reservation {
    private int idReservation;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private StatutReservation statut;
    private double prixTotal;
    private Utilisateur conducteur;
    private Vehicule vehicule;
    private PlaceParking place;
    private Paiement paiement;
    private LocalDateTime creeLe;
    private LocalDateTime misAJourLe;

    public Reservation() {
        this.statut = StatutReservation.EN_ATTENTE;
    }

    public LocalDateTime getCreeLe() {
        return creeLe;
    }

    public void setCreeLe(LocalDateTime creeLe) {
        this.creeLe = creeLe;
    }

    public LocalDateTime getMisAJourLe() {
        return misAJourLe;
    }

    public void setMisAJourLe(LocalDateTime misAJourLe) {
        this.misAJourLe = misAJourLe;
    }

    public boolean chevauche(LocalDateTime debut, LocalDateTime fin) {
        return dateDebut != null && dateFin != null && debut.isBefore(dateFin) && fin.isAfter(dateDebut);
    }

    public Reservation(int idReservation, LocalDateTime dateDebut, LocalDateTime dateFin, StatutReservation statut, double prixTotal, Utilisateur conducteur, Vehicule vehicule, PlaceParking place) {
        this.idReservation = idReservation;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.statut = statut != null ? statut : StatutReservation.EN_ATTENTE;
        this.prixTotal = prixTotal;
        this.conducteur = conducteur;
        this.vehicule = vehicule;
        this.place = place;
    }

    public long calculerDuree() {
        if (dateDebut != null && dateFin != null) {
            return Duration.between(dateDebut, dateFin).toHours();
        }
        return 0;
    }

    public void annuler() {
        this.statut = StatutReservation.ANNULEE;
        if (this.paiement != null) {
            this.paiement.rembourser();
        }
    }

    public void confirmer() {
        this.statut = StatutReservation.CONFIRMEE;
    }

    // Getters et Setters
    public int getIdReservation() {
        return idReservation;
    }

    public void setIdReservation(int idReservation) {
        this.idReservation = idReservation;
    }

    public LocalDateTime getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDateTime dateDebut) {
        this.dateDebut = dateDebut;
    }

    public LocalDateTime getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDateTime dateFin) {
        this.dateFin = dateFin;
    }

    public StatutReservation getStatut() {
        return statut;
    }

    public void setStatut(StatutReservation statut) {
        this.statut = statut;
    }

    public double getPrixTotal() {
        return prixTotal;
    }

    public void setPrixTotal(double prixTotal) {
        this.prixTotal = prixTotal;
    }

    public Utilisateur getConducteur() {
        return conducteur;
    }

    public void setConducteur(Utilisateur conducteur) {
        this.conducteur = conducteur;
    }

    public Vehicule getVehicule() {
        return vehicule;
    }

    public void setVehicule(Vehicule vehicule) {
        this.vehicule = vehicule;
    }

    public PlaceParking getPlace() {
        return place;
    }

    public void setPlace(PlaceParking place) {
        this.place = place;
    }

    public Paiement getPaiement() {
        return paiement;
    }

    public void setPaiement(Paiement paiement) {
        this.paiement = paiement;
        if (paiement != null && paiement.getReservation() != this) {
            paiement.setReservation(this);
        }
    }
}
