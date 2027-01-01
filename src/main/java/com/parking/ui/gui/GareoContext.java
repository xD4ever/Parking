package com.parking.ui.gui;

import com.parking.modele.utilisateur.Utilisateur;
import com.parking.ui.gui.Router.Screen;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** État partagé par les écrans : le client de l'API, l'utilisateur connecté et les choix en cours. */
public final class GareoContext {
    private static final GareoContext INSTANCE = new GareoContext();
    private ApiClient api;
    private Utilisateur utilisateur;
    private boolean inscriptionDemandee;
    private Recherche recherche = Recherche.parDefaut();
    private Integer placeChoisie;
    private Integer parkingChoisi;
    private String vehiculeParDefaut;
    /** Véhicule sélectionné sur la page de détail (repris par le choix de l'étage), ou null. */
    private String vehiculeChoisi;
    /** Démo « choix de l'étage » : id de réservation -> « niveau -3 · place C8 » (gardé le temps de la session). */
    private final java.util.Map<Integer, String> placesExactes = new java.util.HashMap<>();
    /** Écran à afficher juste après la connexion (là où l'invité voulait aller), ou null. */
    private Screen ecranApresConnexion;

    /** Critères saisis sur l'accueil, affichés en haut des résultats. typeVehicule : THERMIQUE, ELECTRIQUE ou CAMION. */
    public record Recherche(String destination, LocalDateTime debut, int heures, String typeVehicule) {
        static Recherche parDefaut() {
            LocalDateTime demain14h = LocalDate.now().plusDays(1).atTime(14, 0);
            return new Recherche("Gare de Valenciennes", demain14h, 3, "ELECTRIQUE");
        }
    }

    private GareoContext() {
        configurer("http://localhost:7070/api/v1");
    }

    public static GareoContext getInstance() { return INSTANCE; }

    /** Adresse de l'API REST (appelé une fois au démarrage par Main). */
    public void configurer(String urlApi) {
        this.api = new ApiClient(urlApi);
        // jeton refusé par l'API : on repasse en mode « sans compte »
        api.surSessionExpiree(() -> utilisateur = null);
    }

    public ApiClient getApi() { return api; }
    public Utilisateur getUtilisateur() { return utilisateur; }
    public void setUtilisateur(Utilisateur utilisateur) { this.utilisateur = utilisateur; }
    public boolean estConnecte() { return utilisateur != null; }

    /** Vrai si personne n'est connecté (visiteur sans compte). */
    public boolean estInvite() { return utilisateur == null; }

    public Recherche getRecherche() { return recherche; }
    public void setRecherche(Recherche recherche) { this.recherche = recherche; }

    /** Parking ouvert dans l'écran de détail (id de l'API) : on y réserve, la place est attribuée ou choisie. */
    public Integer getParkingChoisi() { return parkingChoisi; }
    public void setParkingChoisi(Integer parkingChoisi) { this.parkingChoisi = parkingChoisi; }

    /** Place ouverte dans l'écran de détail (id de l'API). */
    public Integer getPlaceChoisie() { return placeChoisie; }
    public void setPlaceChoisie(Integer placeChoisie) { this.placeChoisie = placeChoisie; }

    /** Immatriculation du véhicule choisi par défaut dans « Profil et véhicules ». */
    public String getVehiculeParDefaut() { return vehiculeParDefaut; }
    public void setVehiculeParDefaut(String immatriculation) { this.vehiculeParDefaut = immatriculation; }

    public String getVehiculeChoisi() { return vehiculeChoisi; }
    public void setVehiculeChoisi(String immatriculation) { this.vehiculeChoisi = immatriculation; }

    public String getPlaceExacte(int idReservation) { return placesExactes.get(idReservation); }
    public void setPlaceExacte(int idReservation, String description) { placesExactes.put(idReservation, description); }

    /** Écran à rouvrir après la connexion (ex : la place qu'on voulait réserver), ou null. */
    public Screen getEcranApresConnexion() { return ecranApresConnexion; }
    public void setEcranApresConnexion(Screen ecran) { this.ecranApresConnexion = ecran; }

    /** Onglet à ouvrir sur l'écran de connexion : true = « Créer un compte ». */
    public boolean isInscriptionDemandee() { return inscriptionDemandee; }
    public void setInscriptionDemandee(boolean inscription) { this.inscriptionDemandee = inscription; }

    /** Relit le compte depuis l'API (rôle à jour). */
    public void rafraichirUtilisateur() {
        if (utilisateur == null) {
            return;
        }
        try {
            utilisateur = api.moi();
        } catch (ApiClient.ErreurApi ignore) {
            // compte inchangé : l'écran suivant affichera l'erreur s'il y en a une
        }
    }

    public void deconnecter() {
        api.deconnexion();
        utilisateur = null;
        vehiculeParDefaut = null;
        ecranApresConnexion = null;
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
