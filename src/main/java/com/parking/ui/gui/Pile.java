package com.parking.ui.gui;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Empile des composants de haut en bas.
 * ajouter()        : l'élément prend toute la largeur ;
 * ajouterNaturel() : il garde sa largeur naturelle, à gauche (ajouterCentre / ajouterDroite pour l'aligner autrement).
 * Chaque élément reçoit sa hauteur préférée calculée pour la largeur disponible (textes qui passent à la ligne).
 */
public class Pile extends JPanel {
    private enum Alignement { PLEIN, GAUCHE, CENTRE, DROITE }

    private final Map<Component, Alignement> alignements = new HashMap<>();

    public Pile() {
        setOpaque(false);
        setLayout(new Disposition());
    }

    public Pile ajouter(Component c) {
        return placer(c, Alignement.PLEIN);
    }

    public Pile ajouterNaturel(Component c) {
        return placer(c, Alignement.GAUCHE);
    }

    public Pile ajouterCentre(Component c) {
        return placer(c, Alignement.CENTRE);
    }

    public Pile ajouterDroite(Component c) {
        return placer(c, Alignement.DROITE);
    }

    public Pile espace(int hauteur) {
        return placer(Box.createVerticalStrut(hauteur), Alignement.GAUCHE);
    }

    private Pile placer(Component c, Alignement a) {
        alignements.put(c, a);
        add(c);
        return this;
    }

    /** Hauteur préférée d'un élément pour une largeur donnée. */
    static Dimension taillePour(Component c, int largeur) {
        if (largeur > 0 && c instanceof Paragraphe) {
            return ((Paragraphe) c).taillePour(largeur);
        }
        if (largeur > 0 && c.getWidth() != largeur) {
            c.setSize(largeur, Math.max(c.getHeight(), 1));
        }
        return c.getPreferredSize();
    }

    private class Disposition implements LayoutManager {
        @Override
        public void layoutContainer(Container parent) {
            Insets in = parent.getInsets();
            int largeur = parent.getWidth() - in.left - in.right;
            int y = in.top;
            for (Component c : parent.getComponents()) {
                Alignement a = alignements.getOrDefault(c, Alignement.PLEIN);
                Dimension pref = a == Alignement.PLEIN ? taillePour(c, largeur) : c.getPreferredSize();
                int w = a == Alignement.PLEIN ? largeur : Math.min(pref.width, largeur);
                if (a != Alignement.PLEIN && w < pref.width) {
                    pref = taillePour(c, w);
                }
                int x = in.left;
                if (a == Alignement.CENTRE) {
                    x += (largeur - w) / 2;
                } else if (a == Alignement.DROITE) {
                    x += largeur - w;
                }
                c.setBounds(x, y, w, pref.height);
                y += pref.height;
            }
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            Insets in = parent.getInsets();
            int largeur = parent.getWidth() > 0 ? parent.getWidth() - in.left - in.right : 0;
            int w = 0;
            int h = 0;
            for (Component c : parent.getComponents()) {
                boolean plein = alignements.getOrDefault(c, Alignement.PLEIN) == Alignement.PLEIN;
                Dimension pref = plein ? taillePour(c, largeur) : c.getPreferredSize();
                w = Math.max(w, pref.width);
                h += pref.height;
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
            alignements.remove(comp);
        }
    }
}
