package com.parking.ui.gui;

/** Liste des écrans, avec pour chacun le type d'en-tête et l'onglet de navigation actif. */
public final class Router {

    /** En-tête affiché au-dessus de l'écran. */
    public enum Entete { STANDARD, AUCUN, PRO, ADMIN }

    public enum Screen {
        HOME(Entete.STANDARD, "Accueil"),               // maquette p.1
        AUTH(Entete.AUCUN, null),                       // p.2 et 3
        PROFILE(Entete.STANDARD, null),                 // p.4 profil et véhicules
        SEARCH(Entete.STANDARD, "Accueil"),             // p.5 résultats
        DETAIL(Entete.STANDARD, "Accueil"),             // p.6 détail + paiement
        RESERVATIONS(Entete.STANDARD, "Mes réservations"), // p.7
        LIVE(Entete.STANDARD, "Mes réservations"),      // p.8 suivi en direct
        ADD_PLACE(Entete.STANDARD, "Ajouter un parking"), // p.9 à 12
        LOUEUR(Entete.STANDARD, null),                  // p.13 espace loueur
        PRO(Entete.PRO, "Accueil"),                     // p.14 espace pro
        EVENTS(Entete.PRO, "Événements"),               // p.15 soir de match
        ADMIN(Entete.ADMIN, "Places à vérifier"),       // p.16
        FUTURE(Entete.STANDARD, "Accueil");             // p.17 vision future

        public final Entete entete;
        public final String ongletActif;

        Screen(Entete entete, String ongletActif) {
            this.entete = entete;
            this.ongletActif = ongletActif;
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
