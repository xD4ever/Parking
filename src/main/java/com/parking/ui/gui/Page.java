package com.parking.ui.gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Mise en page des écrans, comme une page web :
 *  - defilante()      : contenu centré (largeur max) avec défilement vertical ;
 *  - pleineLargeur()  : contenu sur toute la largeur (bandeaux photo), avec défilement ;
 *  - Bande            : bandeau pleine largeur dont le contenu est centré.
 */
public final class Page {
    public static final int LARGEUR_MAX = 1300;
    public static final int MARGE_COTE = 56;

    private Page() {
    }

    /** Contenu centré, largeur max LARGEUR_MAX, marges en haut et en bas. */
    public static JScrollPane defilante(JComponent contenu, Color fond, int margeHaut, int margeBas) {
        return pleineLargeur(new Bande(contenu, fond, margeHaut, margeBas), fond);
    }

    /** Contenu sur toute la largeur de la fenêtre (il gère lui-même ses bandeaux). */
    public static JScrollPane pleineLargeur(JComponent contenu, Color fond) {
        JPanel suiveur = new Suiveur(contenu, fond);
        return defiler(suiveur, fond);
    }

    private static JScrollPane defiler(JComponent vue, Color fond) {
        JScrollPane defile = new JScrollPane(vue);
        defile.setBorder(null);
        defile.getViewport().setBackground(fond);
        defile.getVerticalScrollBar().setUnitIncrement(18);
        defile.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        return defile;
    }

    /** Bandeau pleine largeur : le contenu est centré, avec une largeur maximale et des marges latérales. */
    public static class Bande extends JPanel {
        private final JComponent contenu;

        public Bande(JComponent contenu, Color fond, int margeHaut, int margeBas) {
            super(null);
            this.contenu = contenu;
            setBackground(fond);
            setOpaque(fond != null);
            setBorder(new EmptyBorder(margeHaut, 0, margeBas, 0));
            add(contenu);
        }

        private int largeurContenu(int largeurTotale) {
            return Math.min(LARGEUR_MAX, Math.max(300, largeurTotale - 2 * MARGE_COTE));
        }

        @Override
        public void doLayout() {
            Insets in = getInsets();
            int w = largeurContenu(getWidth());
            contenu.setSize(w, 10);
            int h = Math.max(contenu.getPreferredSize().height, getHeight() - in.top - in.bottom);
            contenu.setBounds((getWidth() - w) / 2, in.top, w, h);
        }

        @Override
        public Dimension getPreferredSize() {
            Insets in = getInsets();
            int w = getWidth() > 0 ? getWidth() : (getParent() != null ? getParent().getWidth() : 1400);
            contenu.setSize(largeurContenu(w), 10);
            return new Dimension(w, contenu.getPreferredSize().height + in.top + in.bottom);
        }
    }

    /** Vue de défilement qui suit la largeur de la fenêtre et remplit au moins sa hauteur. */
    private static class Suiveur extends JPanel implements Scrollable {
        private final JComponent contenu;

        Suiveur(JComponent contenu, Color fond) {
            super(new BorderLayout());
            this.contenu = contenu;
            setBackground(fond);
            add(contenu, BorderLayout.CENTER);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
            return r.height - 40;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() > getPreferredSize().height;
        }
    }
}
