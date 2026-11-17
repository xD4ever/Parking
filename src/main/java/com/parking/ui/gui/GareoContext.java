package com.parking.ui.gui;

import com.parking.modele.utilisateur.Utilisateur;

/** État partagé par les écrans : le client de l'API et l'utilisateur connecté. */
public final class GareoContext {
    private static final GareoContext INSTANCE = new GareoContext();
    private ApiClient api = new ApiClient("http://localhost:7070/api/v1");
    private Utilisateur utilisateur;

    private GareoContext() { }
    public static GareoContext getInstance() { return INSTANCE; }

    /** Adresse de l'API REST (appelé une fois au démarrage par Main). */
    public void configurer(String urlApi) { this.api = new ApiClient(urlApi); }

    public ApiClient getApi() { return api; }
    public Utilisateur getUtilisateur() { return utilisateur; }
    public void setUtilisateur(Utilisateur utilisateur) { this.utilisateur = utilisateur; }

    public void deconnecter() {
        api.deconnexion();
        utilisateur = null;
    }
}
