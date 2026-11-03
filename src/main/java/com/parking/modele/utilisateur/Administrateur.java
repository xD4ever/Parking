package com.parking.modele.utilisateur;

import java.time.LocalDateTime;

// Responsable : Malek
public class Administrateur extends Utilisateur {

    public Administrateur() {
        super();
        this.role = "ADMIN";
    }

    public Administrateur(int idUtilisateur, String nom, String prenom, String email, String motDePasseHache, String telephone, LocalDateTime dateInscription) {
        super(idUtilisateur, nom, prenom, email, motDePasseHache, telephone, dateInscription, "ADMIN");
    }

    public void supprimerUtilisateur(int idUtilisateur) {
        // Logique de suppression/bannissement d'un utilisateur par l'administrateur
    }

    public void validerPlace(int idPlace) {
        // Logique de validation ou modération d'une place de parking
    }
}
