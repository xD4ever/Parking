package com.parking.ui.gui;

import java.awt.Color;

/** Carte blanche « rien à afficher » ou « erreur », avec un bouton d'action facultatif. */
public final class EtatVide {
    private EtatVide() {
    }

    public static Carte carte(String titre, String texte, Bouton action) {
        return carte(titre, texte, UITheme.TEXTE_DOUX, action);
    }

    /** Variante pour une erreur de l'API (texte en rouge). */
    public static Carte erreur(String titre, String texte, Bouton action) {
        return carte(titre, texte, UITheme.ROUGE, action);
    }

    private static Carte carte(String titre, String texte, Color couleurTexte, Bouton action) {
        Pile p = new Pile();
        p.ajouter(UITheme.titreSection(titre, 21));
        p.espace(8);
        p.ajouter(UITheme.paragraphe(texte, 15.5f, couleurTexte, 680));
        if (action != null) {
            p.espace(16);
            p.ajouterNaturel(action);
        }
        Carte c = new Carte(UITheme.BLANC).marge(26, 26);
        c.add(p);
        return c;
    }
}
