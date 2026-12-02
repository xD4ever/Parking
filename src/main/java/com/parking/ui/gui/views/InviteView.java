package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/**
 * Ce que voit un invité (sans compte) sur un écran réservé aux utilisateurs connectés :
 * à quoi sert l'écran, deux boutons pour se connecter ou créer un compte, et ce qu'il peut déjà faire sans compte.
 * Après la connexion, il arrive directement sur l'écran qu'il voulait ouvrir.
 */
public class InviteView extends JPanel {
    private final Consumer<Screen> navigate;
    private final JPanel conteneur = new JPanel(new BorderLayout());
    private Screen cible = Screen.RESERVATIONS;

    public InviteView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout());
        conteneur.setOpaque(false);
        add(Page.defilante(conteneur, UITheme.FOND, 50, 60), BorderLayout.CENTER);
        configurer(cible);
    }

    /** Prépare la page pour l'écran que l'invité voulait ouvrir. */
    public void configurer(Screen ecran) {
        this.cible = ecran;
        String[] textes = textes(ecran);
        Icones.Icone icone = icone(ecran);

        Pile p = new Pile();
        p.ajouterCentre(UITheme.pastille(icone, 64, UITheme.NOIR, 20));
        p.espace(22);
        // titre sur deux graisses, qui passe à la ligne si besoin
        JLabel titre = UITheme.paragraphe("<center>" + UITheme.point(textes[0]) + " <b>" + textes[1] + "</b></center>",
                38, UITheme.TEXTE, 540);
        titre.setFont(UITheme.titre(38, false));
        p.ajouterCentre(titre);
        p.espace(12);
        JLabel texte = UITheme.paragraphe("<center>" + textes[2] + "</center>", 16.5f, UITheme.TEXTE_DOUX, 480);
        p.ajouter(texte); // toute la largeur : le texte centré passe à la ligne sans être coupé
        p.espace(26);

        Ligne boutons = new Ligne(12);
        boutons.ajouter(new Bouton("Se connecter", Bouton.Style.NOIR).marges(16, 30).taille(16.5f).action(() -> connexion(false)));
        boutons.ajouter(new Bouton("Créer un compte", Bouton.Style.CONTOUR).marges(16, 30).taille(16.5f).action(() -> connexion(true)));
        p.ajouterCentre(boutons);
        p.espace(10);
        p.ajouterCentre(UITheme.texte("Gratuit, en 30 secondes. Tu reviens ensuite directement ici.", 13.5f, false, UITheme.TEXTE_DOUX));
        p.espace(26);
        JSeparator sep = new JSeparator();
        sep.setForeground(UITheme.LIGNE);
        p.ajouter(sep);
        p.espace(22);

        // ce qu'un invité peut déjà faire
        p.ajouterCentre(UITheme.texte("Sans compte, tu peux déjà :", 15, true, UITheme.TEXTE));
        p.espace(12);
        Ligne avantages = new Ligne(22);
        for (String a : new String[]{"Chercher une place", "Comparer les prix", "Voir les détails d'accès"}) {
            JLabel l = UITheme.texte(a, 14.5f, false, UITheme.TEXTE);
            l.setIcon(Icones.coche(15, UITheme.VERT));
            l.setIconTextGap(6);
            avantages.ajouter(l);
        }
        p.ajouterCentre(avantages);
        p.espace(16);
        p.ajouterCentre(UITheme.lien("Chercher une place sans compte", 15, UITheme.TEXTE, () -> navigate.accept(Screen.HOME)));

        Carte carte = new Carte(UITheme.BLANC).rayon(36).marge(44, 48).largeur(640);
        carte.add(p);
        JPanel centre = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        centre.setOpaque(false);
        centre.add(carte);

        conteneur.removeAll();
        conteneur.add(centre, BorderLayout.NORTH);
        conteneur.revalidate();
        conteneur.repaint();
    }

    /** Ouvre la connexion en retenant l'écran à afficher ensuite. */
    private void connexion(boolean inscription) {
        GareoContext.getInstance().setEcranApresConnexion(cible);
        GareoContext.getInstance().setInscriptionDemandee(inscription);
        navigate.accept(Screen.AUTH);
    }

    /** Titre (2 parties) et explication pour chaque écran réservé. */
    private static String[] textes(Screen ecran) {
        switch (ecran) {
            case PROFILE:
                return new String[]{"Ton profil", "et tes véhicules.",
                        "Enregistre tes véhicules pour ne voir que les places compatibles et réserver en un clic."};
            case LOUEUR:
                return new String[]{"Ton espace", "loueur.",
                        "Suis tes revenus, tes places et leurs réservations."};
            case ADD_PLACE:
                return new String[]{"Loue ta place,", "gagne de l'argent.",
                        "Crée ton compte ou connecte-toi pour publier ta place : fixe ton tarif et tes créneaux, "
                                + "un administrateur la vérifie avant sa mise en ligne."};
            case ADMIN:
            case ADMIN_USERS:
            case ADMIN_RESERVATIONS:
                return new String[]{"Espace", "administrateur.",
                        "Cet espace est réservé à l'équipe Garéo. Connecte-toi avec un compte administrateur."};
            case LIVE:
                return new String[]{"Ton suivi", "en direct.",
                        "Connecte-toi pour suivre le temps restant de ta réservation et prolonger si besoin."};
            default:
                return new String[]{"Tes réservations,", "au même endroit.",
                        "Connecte-toi pour retrouver tes réservations en cours et à venir, ton suivi en direct et tes reçus."};
        }
    }

    private static Icones.Icone icone(Screen ecran) {
        switch (ecran) {
            case PROFILE:
                return Icones.voiture(28, UITheme.LIME);
            case LOUEUR:
            case ADD_PLACE:
                return Icones.plusCercle(28, UITheme.LIME);
            case ADMIN:
            case ADMIN_USERS:
            case ADMIN_RESERVATIONS:
                return Icones.cadenas(28, UITheme.LIME);
            default:
                return Icones.calendrier(28, UITheme.LIME);
        }
    }
}
