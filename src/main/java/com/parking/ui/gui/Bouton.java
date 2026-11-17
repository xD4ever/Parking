package com.parking.ui.gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Bouton en forme de pilule, dans les différents styles des maquettes. */
public class Bouton extends JButton {

    public enum Style {
        /** fond noir, texte lime (bouton principal) */
        NOIR(UITheme.NOIR, UITheme.LIME, null),
        /** fond lime, texte noir */
        LIME(UITheme.LIME, UITheme.NOIR, null),
        /** fond transparent, bord noir */
        CONTOUR(null, UITheme.NOIR, UITheme.NOIR),
        /** fond gris clair */
        GRIS(UITheme.CHAMP, UITheme.NOIR, null),
        /** fond blanc */
        BLANC(UITheme.BLANC, UITheme.NOIR, null),
        /** fond blanc, bord gris clair */
        CONTOUR_CLAIR(UITheme.BLANC, UITheme.NOIR, new Color(0xD5D6D0)),
        /** sur fond noir : transparent, bord gris foncé, texte blanc */
        SOMBRE(null, Color.WHITE, UITheme.SOMBRE_BORD),
        /** sur fond noir : gris très foncé, texte blanc */
        SOMBRE_PLEIN(UITheme.NOIR, Color.WHITE, UITheme.SOMBRE_BORD),
        /** lien discret sans fond */
        TEXTE(null, UITheme.NOIR, null);

        final Color fond;
        final Color texte;
        final Color bord;

        Style(Color fond, Color texte, Color bord) {
            this.fond = fond;
            this.texte = texte;
            this.bord = bord;
        }
    }

    private Style style;
    private Icon iconeGauche;
    private int rayon = -1; // -1 = pilule

    public Bouton(String texte, Style style) {
        super(texte);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(UITheme.texte(14.5f, true));
        setBorder(new EmptyBorder(11, 22, 11, 22));
        setStyle(style);
    }

    public Bouton style(Style nouveau) {
        setStyle(nouveau);
        return this;
    }

    public void setStyle(Style nouveau) {
        this.style = nouveau;
        setForeground(nouveau.texte);
        if (iconeGauche instanceof Icones.Icone) {
            ((Icones.Icone) iconeGauche).couleur(nouveau.texte);
        }
        repaint();
    }

    public Style getStyle() {
        return style;
    }

    public Bouton marges(int haut, int cote) {
        setBorder(new EmptyBorder(haut, cote, haut, cote));
        return this;
    }

    public Bouton taille(float taille) {
        setFont(UITheme.texte(taille, true));
        return this;
    }

    /** Coins arrondis au lieu de la forme pilule. */
    public Bouton rayon(int r) {
        this.rayon = r;
        return this;
    }

    public Bouton icone(Icones.Icone icone) {
        this.iconeGauche = icone.couleur(style.texte);
        setIcon(iconeGauche);
        setIconTextGap(8);
        return this;
    }

    public Bouton action(Runnable action) {
        addActionListener(e -> action.run());
        return this;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = UITheme.lisse(g0);
        int arc = rayon < 0 ? getHeight() : rayon;
        boolean survol = getModel().isRollover() || getModel().isPressed();
        if (style.fond != null) {
            g.setColor(survol ? assombrir(style.fond) : style.fond);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
        } else if (survol && style != Style.TEXTE) {
            g.setColor(new Color(128, 128, 128, 30));
            g.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
        }
        if (style.bord != null) {
            g.setColor(style.bord);
            g.setStroke(new BasicStroke(1.5f));
            g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, arc, arc);
        }
        g.dispose();
        super.paintComponent(g0);
    }

    private static Color assombrir(Color c) {
        if (c.equals(UITheme.NOIR)) {
            return new Color(0x2A2A28);
        }
        return new Color(Math.max(0, c.getRed() - 18), Math.max(0, c.getGreen() - 18), Math.max(0, c.getBlue() - 18));
    }
}
