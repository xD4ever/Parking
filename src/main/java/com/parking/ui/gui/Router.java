package com.parking.ui.gui;

/** Liste des écrans, avec pour chacun le type d'en-tête, l'onglet de navigation actif et un titre. */
public final class Router {

    /** En-tête affiché au-dessus de l'écran. */
    public enum Entete { STANDARD, AUCUN, PRO, ADMIN }

    public enum Screen {
        HOME(Entete.STANDARD, "Accueil", "Accueil"),                         // maquette p.1
        AUTH(Entete.AUCUN, null, "Connexion"),                               // p.2 et 3
        PROFILE(Entete.STANDARD, null, "Profil et véhicules"),               // p.4
        SEARCH(Entete.STANDARD, "Accueil", "Résultats"),                     // p.5
        DETAIL(Entete.STANDARD, "Accueil", "Détail de la place"),            // p.6
        RESERVATIONS(Entete.STANDARD, "Mes réservations", "Mes réservations"), // p.7
        LIVE(Entete.STANDARD, "Mes réservations", "Suivi en direct"),        // p.8
        ADD_PLACE(Entete.STANDARD, "Ajouter un parking", "Louer ma place"),  // p.9 à 12
        LOUEUR(Entete.STANDARD, null, "Espace loueur"),                      // p.13
        PRO(Entete.PRO, "Accueil", "Espace pro"),                            // p.14
        EVENTS(Entete.PRO, "Événements", "Soir de match"),                   // p.15
        ADMIN(Entete.ADMIN, "Places à vérifier", "Places à vérifier"),       // p.16
        ADMIN_USERS(Entete.ADMIN, "Utilisateurs", "Utilisateurs"),
        ADMIN_RESERVATIONS(Entete.ADMIN, "Réservations", "Toutes les réservations"),
        FUTURE(Entete.STANDARD, "Accueil", "Choix de l'étage");              // p.17

        public final Entete entete;
        public final String ongletActif;
        /** Nom de l'écran, affiché par le bouton retour (« ‹ Mes réservations »). */
        public final String titre;

        Screen(Entete entete, String ongletActif, String titre) {
            this.entete = entete;
            this.ongletActif = ongletActif;
            this.titre = titre;
        }

        /** Écrans réservés aux utilisateurs connectés : un invité voit à la place une invitation à se connecter. */
        public boolean compteRequis() {
            return this == PROFILE || this == RESERVATIONS || this == LIVE || this == LOUEUR || this == ADD_PLACE
                    || entete == Entete.ADMIN;
        }

        /** Écrans à fond noir. */
        public boolean estSombre() {
            return this == EVENTS || this == FUTURE;
        }
    }

    /** Un écran qui doit se mettre à jour quand on l'affiche (utilisateur connecté, données...). */
    public interface Rafraichissable {
        void rafraichir();
    }

    private Router() {
    }
}
