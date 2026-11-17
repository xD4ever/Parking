package com.parking.ui.gui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * Icônes au trait dessinées en Java2D (même rendu sur tous les systèmes, pas de fichier image).
 * Chaque icône est dessinée dans un carré de 24 x 24 puis mise à l'échelle.
 */
public final class Icones {
    private Icones() {
    }

    /** Dessin d'une icône dans un repère 24 x 24. */
    interface Dessin {
        void dessiner(Graphics2D g);
    }

    /** Icône Swing dont on peut changer la couleur. */
    public static class Icone implements Icon {
        private final int taille;
        private final Dessin dessin;
        private Color couleur;

        Icone(int taille, Color couleur, Dessin dessin) {
            this.taille = taille;
            this.couleur = couleur;
            this.dessin = dessin;
        }

        public Icone couleur(Color c) {
            this.couleur = c;
            return this;
        }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = UITheme.lisse(g0);
            g.translate(x, y);
            g.scale(taille / 24.0, taille / 24.0);
            g.setColor(couleur);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            dessin.dessiner(g);
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return taille;
        }

        @Override
        public int getIconHeight() {
            return taille;
        }
    }

    public static Icone maison(int t, Color c) {
        return new Icone(t, c, g -> {
            Path2D p = new Path2D.Float();
            p.moveTo(3, 10.5); p.lineTo(12, 3.5); p.lineTo(21, 10.5); p.lineTo(21, 20.5); p.lineTo(3, 20.5); p.closePath();
            g.draw(p);
            g.draw(new Line2D.Float(9.5f, 20.5f, 9.5f, 14f));
            g.draw(new Line2D.Float(9.5f, 14f, 14.5f, 14f));
            g.draw(new Line2D.Float(14.5f, 14f, 14.5f, 20.5f));
        });
    }

    public static Icone calendrier(int t, Color c) {
        return new Icone(t, c, g -> {
            g.draw(new RoundRectangle2D.Float(3.5f, 5, 17, 15.5f, 4, 4));
            g.draw(new Line2D.Float(3.5f, 10, 20.5f, 10));
            g.draw(new Line2D.Float(8, 3, 8, 7));
            g.draw(new Line2D.Float(16, 3, 16, 7));
        });
    }

    public static Icone plusCercle(int t, Color c) {
        return new Icone(t, c, g -> {
            g.draw(new Ellipse2D.Float(3, 3, 18, 18));
            g.draw(new Line2D.Float(12, 8, 12, 16));
            g.draw(new Line2D.Float(8, 12, 16, 12));
        });
    }

    public static Icone loupe(int t, Color c) {
        return new Icone(t, c, g -> {
            g.draw(new Ellipse2D.Float(4, 4, 13, 13));
            g.draw(new Line2D.Float(15.5f, 15.5f, 20.5f, 20.5f));
        });
    }

    public static Icone carteBancaire(int t, Color c) {
        return new Icone(t, c, g -> {
            g.draw(new RoundRectangle2D.Float(3, 5.5f, 18, 13, 4, 4));
            g.draw(new Line2D.Float(3, 10, 21, 10));
        });
    }

    public static Icone eclair(int t, Color c) {
        return new Icone(t, c, g -> {
            Path2D p = new Path2D.Float();
            p.moveTo(13.5, 2.5); p.lineTo(5, 13.5); p.lineTo(11.5, 13.5); p.lineTo(10.5, 21.5); p.lineTo(19, 10.5); p.lineTo(12.5, 10.5); p.closePath();
            g.fill(p);
        });
    }

    /** Voiture vue du dessus (silhouette arrondie avec pare-brise). */
    public static Icone voiture(int t, Color c) {
        return new Icone(t, c, g -> {
            g.fill(new RoundRectangle2D.Float(7, 2, 10, 20, 7, 7));
            Color fond = g.getColor();
            g.setColor(new Color(255, 255, 255, 90));
            g.fill(new RoundRectangle2D.Float(8.5f, 5.5f, 7, 3.5f, 2, 2));
            g.setColor(fond);
        });
    }

    public static Icone epingle(int t, Color c) {
        return new Icone(t, c, g -> {
            Path2D p = new Path2D.Float();
            p.moveTo(12, 21.5);
            p.curveTo(12, 21.5, 4.5, 14.5, 4.5, 9.5);
            p.curveTo(4.5, 5.3, 7.9, 2.5, 12, 2.5);
            p.curveTo(16.1, 2.5, 19.5, 5.3, 19.5, 9.5);
            p.curveTo(19.5, 14.5, 12, 21.5, 12, 21.5);
            g.draw(p);
            g.draw(new Ellipse2D.Float(9.5f, 7, 5, 5));
        });
    }

    public static Icone cloche(int t, Color c) {
        return new Icone(t, c, g -> {
            Path2D p = new Path2D.Float();
            p.moveTo(6, 16.5); p.lineTo(6, 10.5);
            p.curveTo(6, 7, 8.7, 4.5, 12, 4.5);
            p.curveTo(15.3, 4.5, 18, 7, 18, 10.5);
            p.lineTo(18, 16.5); p.lineTo(19.5, 18); p.lineTo(4.5, 18); p.closePath();
            g.draw(p);
            g.draw(new Line2D.Float(10, 21, 14, 21));
        });
    }

    public static Icone cadenas(int t, Color c) {
        return new Icone(t, c, g -> {
            g.draw(new RoundRectangle2D.Float(5, 10.5f, 14, 10.5f, 3, 3));
            g.draw(new Arc2D.Float(8, 3.5f, 8, 12, 0, 180, Arc2D.OPEN));
            g.draw(new Line2D.Float(8, 9.5f, 8, 10.5f));
            g.draw(new Line2D.Float(16, 9.5f, 16, 10.5f));
        });
    }

    public static Icone bouclier(int t, Color c) {
        return new Icone(t, c, g -> {
            Path2D p = new Path2D.Float();
            p.moveTo(12, 2.5); p.lineTo(20, 5.5); p.lineTo(20, 11);
            p.curveTo(20, 16, 16.5, 19.5, 12, 21.5);
            p.curveTo(7.5, 19.5, 4, 16, 4, 11);
            p.lineTo(4, 5.5); p.closePath();
            g.draw(p);
        });
    }

    public static Icone coche(int t, Color c) {
        return new Icone(t, c, g -> {
            g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D p = new Path2D.Float();
            p.moveTo(5, 12.5); p.lineTo(10, 17.5); p.lineTo(19.5, 7);
            g.draw(p);
        });
    }

    public static Icone chevronGauche(int t, Color c) {
        return new Icone(t, c, g -> {
            g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D p = new Path2D.Float();
            p.moveTo(15, 5); p.lineTo(8, 12); p.lineTo(15, 19);
            g.draw(p);
        });
    }

    public static Icone chevronBas(int t, Color c) {
        return new Icone(t, c, g -> {
            g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D p = new Path2D.Float();
            p.moveTo(5, 9); p.lineTo(12, 16); p.lineTo(19, 9);
            g.draw(p);
        });
    }

    public static Icone horloge(int t, Color c) {
        return new Icone(t, c, g -> {
            g.draw(new Ellipse2D.Float(3, 3, 18, 18));
            g.draw(new Line2D.Float(12, 7, 12, 12));
            g.draw(new Line2D.Float(12, 12, 15.5f, 14));
        });
    }

    public static Icone ascenseur(int t, Color c) {
        return new Icone(t, c, g -> {
            g.draw(new RoundRectangle2D.Float(4, 3, 16, 18, 4, 4));
            Path2D haut = new Path2D.Float();
            haut.moveTo(9, 10); haut.lineTo(12, 7); haut.lineTo(15, 10);
            g.draw(haut);
            Path2D bas = new Path2D.Float();
            bas.moveTo(9, 14); bas.lineTo(12, 17); bas.lineTo(15, 14);
            g.draw(bas);
        });
    }

    public static Icone plus(int t, Color c) {
        return new Icone(t, c, g -> {
            g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Float(12, 5, 12, 19));
            g.draw(new Line2D.Float(5, 12, 19, 12));
        });
    }

    public static Icone moins(int t, Color c) {
        return new Icone(t, c, g -> {
            g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Float(5, 12, 19, 12));
        });
    }
}
