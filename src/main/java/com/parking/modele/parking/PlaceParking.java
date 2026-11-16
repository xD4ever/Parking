package com.parking.modele.parking;

import com.parking.modele.utilisateur.Loueur;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Responsable : Mohamed
public class PlaceParking {
    private int idPlace;
    private String numero;
    private TypePlace typePlace;
    private double tarifHoraire;
    private boolean actif;
    private Parking parking;
    private Loueur loueur;
    private List<Disponibilite> disponibilites;
    private StatutValidation statutValidation = StatutValidation.EN_VERIFICATION;
    private LocalDateTime misAJourLe;

    public PlaceParking() {
        this.disponibilites = new ArrayList<>();
        this.actif = true;
    }

    /** Une place n'apparaît dans la recherche que si elle est active ET validée par un administrateur. */
    public boolean estReservable() {
        return actif && statutValidation == StatutValidation.VALIDEE;
    }

    public StatutValidation getStatutValidation() {
        return statutValidation;
    }

    public void setStatutValidation(StatutValidation statutValidation) {
        this.statutValidation = statutValidation;
    }

    public LocalDateTime getMisAJourLe() {
        return misAJourLe;
    }

    public void setMisAJourLe(LocalDateTime misAJourLe) {
        this.misAJourLe = misAJourLe;
    }

    public PlaceParking(int idPlace, String numero, TypePlace typePlace, double tarifHoraire, boolean actif, Parking parking, Loueur loueur) {
        this.idPlace = idPlace;
        this.numero = numero;
        this.typePlace = typePlace;
        this.tarifHoraire = tarifHoraire;
        this.actif = actif;
        this.parking = parking;
        this.loueur = loueur;
        this.disponibilites = new ArrayList<>();
    }

    public double calculerPrix(int nbHeures) {
        if (nbHeures < 0) {
            return 0.0;
        }
        return this.tarifHoraire * nbHeures;
    }

    public boolean estDisponible(LocalDateTime debut, LocalDateTime fin) {
        if (!actif || disponibilites == null || disponibilites.isEmpty()) {
            return false;
        }
        for (Disponibilite d : disponibilites) {
            if (d.chevauche(debut, fin)) {
                return true;
            }
        }
        return false;
    }

    public void ajouterDisponibilite(Disponibilite disponibilite) {
        if (disponibilite != null && !disponibilites.contains(disponibilite)) {
            disponibilites.add(disponibilite);
            disponibilite.setPlace(this);
        }
    }

    // Getters et Setters
    public int getIdPlace() {
        return idPlace;
    }

    public void setIdPlace(int idPlace) {
        this.idPlace = idPlace;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public TypePlace getTypePlace() {
        return typePlace;
    }

    public void setTypePlace(TypePlace typePlace) {
        this.typePlace = typePlace;
    }

    public double getTarifHoraire() {
        return tarifHoraire;
    }

    public void setTarifHoraire(double tarifHoraire) {
        this.tarifHoraire = tarifHoraire;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    public Parking getParking() {
        return parking;
    }

    public void setParking(Parking parking) {
        this.parking = parking;
    }

    public Loueur getLoueur() {
        return loueur;
    }

    public void setLoueur(Loueur loueur) {
        this.loueur = loueur;
    }

    public List<Disponibilite> getDisponibilites() {
        return disponibilites;
    }

    public void setDisponibilites(List<Disponibilite> disponibilites) {
        this.disponibilites = disponibilites;
    }
}
