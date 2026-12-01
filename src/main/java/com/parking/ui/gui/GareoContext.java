package com.parking.ui.gui;

import com.parking.modele.utilisateur.Utilisateur;

/** État partagé par les écrans : le client de l'API et l'utilisateur connecté. */
public final class GareoContext {
    private static final GareoContext INSTANCE = new GareoContext();
    private ApiClient api = new ApiClient("http://localhost:7070/api/v1");
    private Utilisateur utilisateur;
    private boolean inscriptionDemandee;
    private Recherche recherche = Recherche.parDefaut();

    /** Critères saisis sur l'accueil, affichés en haut des résultats. typeVehicule : THERMIQUE, ELECTRIQUE ou CAMION. */
    public record Recherche(String destination, java.time.LocalDateTime debut, int heures, String typeVehicule) {
        static Recherche parDefaut() {
            java.time.LocalDateTime demain14h = java.time.LocalDate.now().plusDays(1).atTime(14, 0);
            return new Recherche("Gare de Valenciennes", demain14h, 3, "ELECTRIQUE");
        }
    }

    public Recherche getRecherche() { return recherche; }
    public void setRecherche(Recherche recherche) { this.recherche = recherche; }

    private GareoContext() { }
    public static GareoContext getInstance() { return INSTANCE; }

    /** Adresse de l'API REST (appelé une fois au démarrage par Main). */
    public void configurer(String urlApi) { this.api = new ApiClient(urlApi); }

    public ApiClient getApi() { return api; }
    public Utilisateur getUtilisateur() { return utilisateur; }
    public void setUtilisateur(Utilisateur utilisateur) { this.utilisateur = utilisateur; }

    /** Écran à afficher juste après la connexion (là où l'invité voulait aller), ou null. */
    private Router.Screen ecranApresConnexion;

    public Router.Screen getEcranApresConnexion() { return ecranApresConnexion; }
    public void setEcranApresConnexion(Router.Screen ecran) { this.ecranApresConnexion = ecran; }

    /** Vrai si personne n'est connecté (visiteur sans compte). */
    public boolean estInvite() { return utilisateur == null; }

    /** Onglet à ouvrir sur l'écran de connexion : true = « Créer un compte ». */
    public boolean isInscriptionDemandee() { return inscriptionDemandee; }
    public void setInscriptionDemandee(boolean inscription) { this.inscriptionDemandee = inscription; }

    public void deconnecter() {
        api.deconnexion();
        utilisateur = null;
    }

    /** « Malek Zouch » -> « MZ ». */
    public static String initiales(Utilisateur u) {
        String p = u.getPrenom() == null || u.getPrenom().isEmpty() ? "" : u.getPrenom().substring(0, 1);
        String n = u.getNom() == null || u.getNom().isEmpty() ? "" : u.getNom().substring(0, 1);
        return (p + n).toUpperCase();
    }

    /** Prénom et nom de l'utilisateur connecté, ou ceux de la démo des maquettes. */
    public String nomAffiche() {
        return utilisateur == null ? "Malek Zouch" : utilisateur.getPrenom() + " " + utilisateur.getNom();
    }
}
