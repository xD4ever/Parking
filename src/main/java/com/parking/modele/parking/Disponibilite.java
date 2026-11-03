package com.parking.modele.parking;

import java.time.LocalDateTime;

// Responsable : Mohamed
public class Disponibilite {
    private int idDisponibilite;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private boolean recurrente;
    private PlaceParking place;

    public Disponibilite() {
    }

    public Disponibilite(int idDisponibilite, LocalDateTime dateDebut, LocalDateTime dateFin, boolean recurrente, PlaceParking place) {
        this.idDisponibilite = idDisponibilite;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.recurrente = recurrente;
        this.place = place;
    }

    public boolean chevauche(LocalDateTime debut, LocalDateTime fin) {
        if (debut == null || fin == null || this.dateDebut == null || this.dateFin == null) {
            return false;
        }
        return debut.isBefore(this.dateFin) && fin.isAfter(this.dateDebut);
    }

    // Getters et Setters
    public int getIdDisponibilite() {
        return idDisponibilite;
    }

    public void setIdDisponibilite(int idDisponibilite) {
        this.idDisponibilite = idDisponibilite;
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

    public boolean isRecurrente() {
        return recurrente;
    }

    public void setRecurrente(boolean recurrente) {
        this.recurrente = recurrente;
    }

    public PlaceParking getPlace() {
        return place;
    }

    public void setPlace(PlaceParking place) {
        this.place = place;
    }
}
