package com.parking.ui.gui;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;

/**
 * Tableau simple dans une carte blanche : un en-tête gris puis des lignes séparées par un filet.
 * Les colonnes ont une largeur proportionnelle (ex : 0.25, 0.25, 0.15...).
 * Option : la dernière colonne (actions, décision) est calée à droite.
 */
public class Tableau extends Carte {
    private final double[] largeurs;
    private final boolean derniereADroite;
    private final Pile lignes = new Pile();
    private final int margeCote = 22;

    public Tableau(double[] largeurs, boolean derniereADroite, String... entetes) {
        this(null, largeurs, derniereADroite, entetes);
    }

    /** Tableau précédé d'un titre (« Mes places »). */
    public Tableau(String titre, double[] largeurs, boolean derniereADroite, String... entetes) {
        super(UITheme.BLANC);
        this.largeurs = largeurs;
        this.derniereADroite = derniereADroite;
        marge(titre == null ? 4 : 22, 0, 4, 0);
        add(lignes, BorderLayout.CENTER);
        if (titre != null) {
            JLabel l = UITheme.titreSection(titre, 21);
            l.setBorder(new EmptyBorder(0, margeCote, 6, margeCote));
            lignes.ajouter(l);
        }
        JComponent[] cellules = new JComponent[entetes.length];
        for (int i = 0; i < entetes.length; i++) {
            cellules[i] = UITheme.texte(entetes[i], 13.5f, false, UITheme.TEXTE_DOUX);
        }
        ajouterLigne(cellules, false, 14);
    }

    /** Ajoute une ligne ; chaque cellule est un composant (texte, badge, bouton...). */
    public void ajouterLigne(JComponent... cellules) {
        ajouterLigne(cellules, true, 15);
    }

    /** Ligne de message sur toute la largeur (« Aucune place en attente... »), hors des colonnes. */
    public void ajouterMessage(String texte) {
        JPanel ligne = new JPanel(new BorderLayout());
        ligne.setOpaque(false);
        ligne.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, UITheme.LIGNE),
                new EmptyBorder(15, margeCote, 15, margeCote)));
        ligne.add(UITheme.texte(texte, 15, false, UITheme.TEXTE_DOUX), BorderLayout.WEST);
        lignes.ajouter(ligne);
    }

    /** Texte de cellule standard. */
    public static JLabel cellule(String texte, boolean gras) {
        return UITheme.texte(texte, 15, gras, UITheme.TEXTE);
    }

    private void ajouterLigne(JComponent[] cellules, boolean filet, int marge) {
        JPanel ligne = new JPanel(new Colonnes());
        ligne.setOpaque(false);
        ligne.setBorder(new CompoundBorder(
                new MatteBorder(filet ? 1 : 0, 0, 0, 0, UITheme.LIGNE),
                new EmptyBorder(marge, margeCote, marge, margeCote)));
        for (JComponent c : cellules) {
            ligne.add(c);
        }
        lignes.ajouter(ligne);
    }

    /** Place les cellules côte à côte selon les fractions de largeur, centrées verticalement. */
    private class Colonnes implements LayoutManager {
        @Override
        public void layoutContainer(Container parent) {
            Insets in = parent.getInsets();
            int largeur = parent.getWidth() - in.left - in.right;
            int hauteur = parent.getHeight() - in.top - in.bottom;
            int x = in.left;
            int n = parent.getComponentCount();
            for (int i = 0; i < n; i++) {
                Component c = parent.getComponent(i);
                int w = (int) Math.round(largeur * largeurs[Math.min(i, largeurs.length - 1)]);
                Dimension pref = c.getPreferredSize();
                int cw = Math.min(pref.width, w);
                int cx = (derniereADroite && i == n - 1) ? in.left + largeur - cw : x;
                c.setBounds(cx, in.top + (hauteur - pref.height) / 2, cw, pref.height);
                x += w;
            }
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            Insets in = parent.getInsets();
            int h = 0;
            for (Component c : parent.getComponents()) {
                h = Math.max(h, c.getPreferredSize().height);
            }
            return new Dimension(400, h + in.top + in.bottom);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return preferredLayoutSize(parent);
        }

        @Override
        public void addLayoutComponent(String name, Component comp) {
        }

        @Override
        public void removeLayoutComponent(Component comp) {
        }
    }
}
