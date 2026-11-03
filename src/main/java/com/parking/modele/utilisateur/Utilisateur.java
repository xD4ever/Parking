package com.parking.modele.utilisateur;

import com.parking.modele.reservation.Reservation;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Responsable : Malek
public class Utilisateur {
    protected int idUtilisateur;
    protected String nom;
    protected String prenom;
    protected String email;
    protected String motDePasseHache;
    protected String telephone;
    protected LocalDateTime dateInscription;
    protected String role;
    protected List<Vehicule> vehicules;
    protected List<Reservation> reservations;

    public Utilisateur() {
        this.vehicules = new ArrayList<>();
        this.reservations = new ArrayList<>();
        this.dateInscription = LocalDateTime.now();
    }

    public Utilisateur(int idUtilisateur, String nom, String prenom, String email, String motDePasseHache, String telephone, LocalDateTime dateInscription, String role) {
        this.idUtilisateur = idUtilisateur;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.motDePasseHache = motDePasseHache;
        this.telephone = telephone;
        this.dateInscription = dateInscription != null ? dateInscription : LocalDateTime.now();
        this.role = role;
        this.vehicules = new ArrayList<>();
        this.reservations = new ArrayList<>();
    }

    public void creerCompte() {
        // Logique métier de création de compte
    }

    public boolean seConnecter(String email, String mdp) {
        // Logique métier d'authentification
        return false;
    }

    public List<Reservation> consulterHistorique() {
        return this.reservations;
    }

    public void ajouterVehicule(Vehicule vehicule) {
        if (vehicule != null && !vehicules.contains(vehicule)) {
            vehicules.add(vehicule);
            vehicule.setProprietaire(this);
        }
    }

    // Getters et Setters
    public int getIdUtilisateur() {
        return idUtilisateur;
    }

    public void setIdUtilisateur(int idUtilisateur) {
        this.idUtilisateur = idUtilisateur;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMotDePasseHache() {
        return motDePasseHache;
    }

    public void setMotDePasseHache(String motDePasseHache) {
        this.motDePasseHache = motDePasseHache;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public LocalDateTime getDateInscription() {
        return dateInscription;
    }

    public void setDateInscription(LocalDateTime dateInscription) {
        this.dateInscription = dateInscription;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public List<Vehicule> getVehicules() {
        return vehicules;
    }

    public void setVehicules(List<Vehicule> vehicules) {
        this.vehicules = vehicules;
    }

    public List<Reservation> getReservations() {
        return reservations;
    }

    public void setReservations(List<Reservation> reservations) {
        this.reservations = reservations;
    }
}
