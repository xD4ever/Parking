package com.parking.ui.gui;

import com.parking.modele.utilisateur.Utilisateur;
import com.parking.service.AuthService;

public final class GareoContext {
    private static final GareoContext INSTANCE = new GareoContext();
    private final AuthService authService = new AuthService();
    private Utilisateur utilisateur;

    private GareoContext() { }
    public static GareoContext getInstance() { return INSTANCE; }
    public AuthService getAuthService() { return authService; }
    public Utilisateur getUtilisateur() { return utilisateur; }
    public void setUtilisateur(Utilisateur utilisateur) { this.utilisateur = utilisateur; }
}
