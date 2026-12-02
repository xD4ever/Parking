package com.parking.ui.gui;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Aligne des composants de gauche à droite, centrés verticalement.
 * ajouter()       : largeur naturelle ;
 * ajouterEtire()  : se partage la place restante (avec un poids) ;
 * pousser()       : ressort vide, ce qui suit part à droite.
 * Sans élément étiré, le contenu reste collé à gauche.
 */
public class Ligne extends JPanel {
    private final int ecart;
    private final Map<Component, Double> poids = new HashMap<>();
    private boolean remplirHauteur = false;
    private boolean enHaut = false;

    public Ligne(int ecart) {
        this.ecart = ecart;
        setOpaque(false);
        setLayout(new Disposition());
    }

    public Ligne ajouter(Component c) {
        add(c);
        return this;
    }

    public Ligne ajouterEtire(Component c) {
        return ajouterEtire(c, 1.0);
    }

    public Ligne ajouterEtire(Component c, double p) {
        poids.put(c, p);
        add(c);
        return this;
    }

    public Ligne pousser() {
        JComponent ressort = new JPanel();
        ressort.setOpaque(false);
        ressort.setPreferredSize(new Dimension(0, 0));
        return ajouterEtire(ressort);
    }

    /** Tous les éléments prennent la hauteur de la ligne (cartes côte à côte de même hauteur). */
    public Ligne remplirHauteur() {
        this.remplirHauteur = true;
        return this;
    }

    /**
     * Éléments alignés en haut au lieu d'être centrés verticalement : pour une ligne de champs de formulaire,
     * dont certains réservent une ligne de message d'erreur en dessous (les saisies restent alignées).
     */
    public Ligne alignerEnHaut() {
        this.enHaut = true;
        return this;
    }

    private class Disposition implements LayoutManager {

        /** Largeur de chaque élément : naturelle, ou part de la place restante pour les éléments étirés. */
        private int[] largeurs(Container parent, int disponible) {
            Component[] cs = parent.getComponents();
            int[] l = new int[cs.length];
            int fixe = ecart * Math.max(0, cs.length - 1);
            double totalPoids = 0;
            for (int i = 0; i < cs.length; i++) {
                if (poids.containsKey(cs[i])) {
                    totalPoids += poids.get(cs[i]);
                } else {
                    l[i] = cs[i].getPreferredSize().width;
                    fixe += l[i];
                }
            }
            int reste = Math.max(0, disponible - fixe);
            for (int i = 0; i < cs.length; i++) {
                if (poids.containsKey(cs[i])) {
                    l[i] = disponible <= 0 ? cs[i].getPreferredSize().width : (int) (reste * poids.get(cs[i]) / totalPoids);
                }
            }
            return l;
        }

        @Override
        public void layoutContainer(Container parent) {
            Insets in = parent.getInsets();
            int largeur = parent.getWidth() - in.left - in.right;
            int hauteur = parent.getHeight() - in.top - in.bottom;
            Component[] cs = parent.getComponents();
            int[] l = largeurs(parent, largeur);
            int x = in.left;
            for (int i = 0; i < cs.length; i++) {
                int h = remplirHauteur ? hauteur : Math.min(hauteur, Pile.taillePour(cs[i], l[i]).height);
                cs[i].setBounds(x, in.top + (enHaut ? 0 : (hauteur - h) / 2), l[i], h);
                x += l[i] + ecart;
            }
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            Insets in = parent.getInsets();
            int disponible = parent.getWidth() > 0 ? parent.getWidth() - in.left - in.right : 0;
            Component[] cs = parent.getComponents();
            int[] l = largeurs(parent, disponible);
            int w = ecart * Math.max(0, cs.length - 1);
            int h = 0;
            for (int i = 0; i < cs.length; i++) {
                Dimension pref = disponible > 0 ? Pile.taillePour(cs[i], l[i]) : cs[i].getPreferredSize();
                w += poids.containsKey(cs[i]) ? cs[i].getPreferredSize().width : l[i];
                h = Math.max(h, pref.height);
            }
            return new Dimension(w + in.left + in.right, h + in.top + in.bottom);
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
            poids.remove(comp);
        }
    }
}
