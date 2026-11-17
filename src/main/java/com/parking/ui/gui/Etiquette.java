package com.parking.ui.gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Petit badge en majuscules (« CONFIRMÉE », « ÉLECTRIQUE », « BIENTÔT »...). */
public class Etiquette extends JLabel {

    public enum Style {
        LIME(UITheme.LIME, UITheme.NOIR, null),
        CONTOUR(null, UITheme.NOIR, UITheme.NOIR),
        GRIS(UITheme.GRIS_TAG, UITheme.NOIR, null),
        NOIR(UITheme.NOIR, Color.WHITE, null),
        NOIR_LIME(UITheme.NOIR, UITheme.LIME, null),
        CONTOUR_GRIS(null, UITheme.NOIR, new Color(0xC9CAC4));

        final Color fond;
        final Color texte;
        final Color bord;

        Style(Color fond, Color texte, Color bord) {
            this.fond = fond;
            this.texte = texte;
            this.bord = bord;
        }
    }

    private final Style style;

    public Etiquette(String texte, Style style) {
        super(texte.toUpperCase());
        this.style = style;
        setFont(UITheme.texte(11.5f, true));
        setForeground(style.texte);
        setBorder(new EmptyBorder(4, 9, 4, 9));
        setHorizontalAlignment(CENTER);
    }

    /** Badge de statut d'une réservation, avec le style des maquettes. */
    public static Etiquette statut(String statut) {
        switch (statut) {
            case "CONFIRMEE":
                return new Etiquette("Confirmée", Style.LIME);
            case "EN_ATTENTE":
                return new Etiquette("En attente", Style.CONTOUR);
            case "TERMINEE":
                return new Etiquette("Terminée", Style.GRIS);
            case "ANNULEE":
                return new Etiquette("Annulée", Style.NOIR);
            default:
                return new Etiquette(statut, Style.GRIS);
        }
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = UITheme.lisse(g0);
        int arc = Math.min(getHeight(), 18);
        if (style.fond != null) {
            g.setColor(style.fond);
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
}
