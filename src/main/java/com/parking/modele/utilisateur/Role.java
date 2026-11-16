package com.parking.modele.utilisateur;

/** Rôle stocké dans la colonne UTILISATEUR.role (héritage en table unique). */
// Responsable : Malek
public enum Role {
    CONDUCTEUR,
    LOUEUR,
    ADMIN;

    public static Role depuis(String valeur) {
        if (valeur == null) {
            return CONDUCTEUR;
        }
        return Role.valueOf(valeur.trim().toUpperCase());
    }
}
