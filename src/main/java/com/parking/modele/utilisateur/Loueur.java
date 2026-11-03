package com.parking.modele.utilisateur;

import com.parking.modele.parking.Disponibilite;
import com.parking.modele.parking.PlaceParking;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Responsable : Malek
public class Loueur extends Utilisateur {
    private double revenusTotaux;
    private List<PlaceParking> places;

    public Loueur() {
        super();
        this.places = new ArrayList<>();
        this.revenusTotaux = 0.0;
        this.role = "LOUEUR";
    }

    public Loueur(int idUtilisateur, String nom, String prenom, String email, String motDePasseHache, String telephone, LocalDateTime dateInscription, double revenusTotaux) {
        super(idUtilisateur, nom, prenom, email, motDePasseHache, telephone, dateInscription, "LOUEUR");
        this.revenusTotaux = revenusTotaux;
        this.places = new ArrayList<>();
    }

    public void publierPlace(PlaceParking place) {
        if (place != null && !places.contains(place)) {
            places.add(place);
            place.setLoueur(this);
        }
    }

    public void definirDisponibilite(PlaceParking place, Disponibilite disponibilite) {
        if (place != null && disponibilite != null) {
            place.ajouterDisponibilite(disponibilite);
        }
    }

    public double consulterRevenus() {
        return this.revenusTotaux;
    }

    public void ajouterRevenus(double montant) {
        if (montant > 0) {
            this.revenusTotaux += montant;
        }
    }

    // Getters et Setters
    public double getRevenusTotaux() {
        return revenusTotaux;
    }

    public void setRevenusTotaux(double revenusTotaux) {
        this.revenusTotaux = revenusTotaux;
    }

    public List<PlaceParking> getPlaces() {
        return places;
    }

    public void setPlaces(List<PlaceParking> places) {
        this.places = places;
    }
}
