package com.parking.ui.gui;

import javax.swing.*;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.View;
import java.awt.*;

/**
 * Texte sur plusieurs lignes qui passe à la ligne selon la place disponible (au plus largeurMax pixels).
 * Accepte du HTML simple (<b>, <font>...). Les mises en page Pile et Ligne demandent sa hauteur
 * pour la largeur qu'elles lui donnent (taillePour).
 */
public class Paragraphe extends JLabel {
    private final int largeurMax;

    public Paragraphe(String texte, float taille, Color couleur, int largeurMax) {
        super("<html>" + texte + "</html>");
        this.largeurMax = largeurMax;
        setFont(UITheme.texte(taille, false));
        setForeground(couleur);
        setVerticalAlignment(TOP);
    }

    /** Taille sans contrainte : largeur naturelle limitée à largeurMax. */
    @Override
    public Dimension getPreferredSize() {
        return taillePour(Integer.MAX_VALUE);
    }

    /** Taille si l'on ne dispose que de « largeur » pixels. */
    public Dimension taillePour(int largeur) {
        View vue = (View) getClientProperty(BasicHTML.propertyKey);
        if (vue == null) {
            return super.getPreferredSize();
        }
        Insets in = getInsets();
        // largeur naturelle mesurée sans contrainte (sinon elle rétrécit à chaque mise en page)
        vue.setSize(100_000, 0);
        int naturelle = (int) Math.ceil(vue.getPreferredSpan(View.X_AXIS));
        int w = Math.max(20, Math.min(naturelle, Math.min(largeurMax, largeur - in.left - in.right)));
        vue.setSize(w, 0);
        int h = (int) Math.ceil(vue.getPreferredSpan(View.Y_AXIS));
        return new Dimension(w + in.left + in.right, h + in.top + in.bottom);
    }
}
