package com.parking.ui.gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Panneau à coins arrondis : la « carte » blanche ou noire omniprésente dans les maquettes. */
public class Carte extends JPanel {
    private Color fond;
    private Color bord;
    private float epaisseurBord = 1.5f;
    private boolean pointille;
    private int rayon = 28;

    public Carte(Color fond) {
        this.fond = fond;
        setOpaque(false);
        setLayout(new BorderLayout());
    }

    public Carte marge(int haut, int cote) {
        setBorder(new EmptyBorder(haut, cote, haut, cote));
        return this;
    }

    public Carte marge(int haut, int gauche, int bas, int droite) {
        setBorder(new EmptyBorder(haut, gauche, bas, droite));
        return this;
    }

    public Carte rayon(int r) {
        this.rayon = r;
        return this;
    }

    private int largeurFixe = -1;

    /** Largeur imposée ; la hauteur reste calculée d'après le contenu. */
    public Carte largeur(int largeur) {
        this.largeurFixe = largeur;
        return this;
    }

    /**
     * Largeur : imposée, sinon naturelle. Hauteur : celle du contenu pour la largeur réelle de la carte
     * (un texte qui passe à la ligne rend la carte plus haute).
     */
    @Override
    public Dimension getPreferredSize() {
        Dimension naturelle = super.getPreferredSize();
        int largeur = largeurFixe >= 0 ? largeurFixe : getWidth();
        if (largeur <= 0 || getComponentCount() != 1 || isPreferredSizeSet()) {
            return largeurFixe >= 0 ? new Dimension(largeurFixe, naturelle.height) : naturelle;
        }
        Insets in = getInsets();
        int h = Pile.taillePour(getComponent(0), largeur - in.left - in.right).height;
        return new Dimension(largeurFixe >= 0 ? largeurFixe : naturelle.width, h + in.top + in.bottom);
    }

    public Carte bord(Color couleur, float epaisseur) {
        this.bord = couleur;
        this.epaisseurBord = epaisseur;
        return this;
    }

    public Carte pointille(Color couleur) {
        this.bord = couleur;
        this.pointille = true;
        return this;
    }

    public void setFond(Color fond) {
        this.fond = fond;
        repaint();
    }

    public void setBord(Color bord) {
        this.bord = bord;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = UITheme.lisse(g0);
        if (fond != null) {
            g.setColor(fond);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), rayon, rayon);
        }
        if (bord != null) {
            g.setColor(bord);
            g.setStroke(pointille
                    ? new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{5f, 5f}, 0f)
                    : new BasicStroke(epaisseurBord));
            float d = epaisseurBord / 2f + 0.5f;
            g.draw(new java.awt.geom.RoundRectangle2D.Float(d, d, getWidth() - 2 * d - 1, getHeight() - 2 * d - 1, rayon, rayon));
        }
        g.dispose();
        super.paintComponent(g0);
    }
}
