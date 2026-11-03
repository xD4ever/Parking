package com.parking.service;

import com.parking.dao.UtilisateurDAO;
import com.parking.modele.utilisateur.Administrateur;
import com.parking.modele.utilisateur.Loueur;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.securite.Hacheur;

import java.time.LocalDateTime;

// Responsable : Malek
public class AuthService {
    private final UtilisateurDAO utilisateurDAO;
    private Utilisateur utilisateurConnecte;

    public AuthService() {
        this.utilisateurDAO = new UtilisateurDAO();
    }

    public AuthService(UtilisateurDAO utilisateurDAO) {
        this.utilisateurDAO = utilisateurDAO;
    }

    public Utilisateur inscription(String nom, String prenom, String email, String motDePasse, String telephone, String role) {
        if (email == null || !email.contains("@") || motDePasse == null || motDePasse.length() < 6) {
            throw new IllegalArgumentException("Informations d'inscription invalides (email valide et mot de passe de 6 caractères minimum requis)");
        }

        if (utilisateurDAO.trouverParEmail(email) != null) {
            throw new IllegalArgumentException("Un utilisateur avec cet email existe déjà");
        }

        String motDePasseHache = Hacheur.hacher(motDePasse);
        Utilisateur nouvelUtilisateur;

        if ("LOUEUR".equalsIgnoreCase(role)) {
            nouvelUtilisateur = new Loueur(0, nom, prenom, email, motDePasseHache, telephone, LocalDateTime.now(), 0.0);
        } else if ("ADMIN".equalsIgnoreCase(role)) {
            nouvelUtilisateur = new Administrateur(0, nom, prenom, email, motDePasseHache, telephone, LocalDateTime.now());
        } else {
            nouvelUtilisateur = new Utilisateur(0, nom, prenom, email, motDePasseHache, telephone, LocalDateTime.now(), "CONDUCTEUR");
        }

        boolean succes = utilisateurDAO.creer(nouvelUtilisateur);
        if (succes) {
            return nouvelUtilisateur;
        }
        return null;
    }

    public Utilisateur connexion(String email, String motDePasse) {
        if (email == null || motDePasse == null) {
            return null;
        }

        Utilisateur utilisateur = utilisateurDAO.trouverParEmail(email);
        if (utilisateur != null && Hacheur.verifier(motDePasse, utilisateur.getMotDePasseHache())) {
            this.utilisateurConnecte = utilisateur;
            return utilisateur;
        }
        return null;
    }

    public void deconnexion() {
        this.utilisateurConnecte = null;
    }

    public Utilisateur getUtilisateurConnecte() {
        return utilisateurConnecte;
    }

    public boolean estConnecte() {
        return utilisateurConnecte != null;
    }
}
