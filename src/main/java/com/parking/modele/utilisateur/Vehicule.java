package com.parking.modele.utilisateur;

import com.parking.modele.parking.PlaceParking;
import com.parking.modele.parking.TypePlace;

// Responsable : Malek
public class Vehicule {
    private String immatriculation;
    private String marque;
    private String modele;
    private TypeVehicule typeVehicule;
    private Utilisateur proprietaire;

    public Vehicule() {
    }

    public Vehicule(String immatriculation, String marque, String modele, TypeVehicule typeVehicule, Utilisateur proprietaire) {
        this.immatriculation = immatriculation;
        this.marque = marque;
        this.modele = modele;
        this.typeVehicule = typeVehicule;
        this.proprietaire = proprietaire;
    }

    public boolean estCompatible(PlaceParking place) {
        if (place == null || place.getTypePlace() == null || this.typeVehicule == null) {
            return false;
        }

        TypePlace typePlace = place.getTypePlace();

        switch (this.typeVehicule) {
            case THERMIQUE:
                return typePlace == TypePlace.STANDARD;
            case ELECTRIQUE:
                return typePlace == TypePlace.STANDARD || typePlace == TypePlace.ELECTRIQUE;
            case CAMION:
                return typePlace == TypePlace.CAMION;
            default:
                return false;
        }
    }

    // Getters et Setters
    public String getImmatriculation() {
        return immatriculation;
    }

    public void setImmatriculation(String immatriculation) {
        this.immatriculation = immatriculation;
    }

    public String getMarque() {
        return marque;
    }

    public void setMarque(String marque) {
        this.marque = marque;
    }

    public String getModele() {
        return modele;
    }

    public void setModele(String modele) {
        this.modele = modele;
    }

    public TypeVehicule getTypeVehicule() {
        return typeVehicule;
    }

    public void setTypeVehicule(TypeVehicule typeVehicule) {
        this.typeVehicule = typeVehicule;
    }

    public Utilisateur getProprietaire() {
        return proprietaire;
    }

    public void setProprietaire(Utilisateur proprietaire) {
        this.proprietaire = proprietaire;
    }
}
