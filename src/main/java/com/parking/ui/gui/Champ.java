package com.parking.ui.gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/**
 * Champs de saisie arrondis avec texte indicatif gris (placeholder), comme sur les maquettes.
 * Le texte des maquettes (« malek@exemple.fr »...) sert d'indication : le champ reste vide.
 */
public final class Champ {
    private Champ() {
    }

    /** Champ texte. fond = BLANC sur une page grise, CHAMP sur une carte blanche. */
    public static Texte texte(String indication, Color fond) {
        return new Texte(indication, fond);
    }

    public static MotDePasse motDePasse(Color fond) {
        return new MotDePasse(fond);
    }

    /** Liste déroulante arrondie. */
    public static JComboBox<String> liste(Color fond, String... choix) {
        JComboBox<String> liste = new JComboBox<>(choix) {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = UITheme.lisse(g0);
                g.setColor(fond);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g.dispose();
                super.paintComponent(g0);
            }
        };
        liste.setOpaque(false);
        liste.setFont(UITheme.texte(15, false));
        liste.setForeground(UITheme.TEXTE);
        liste.setBorder(new EmptyBorder(0, 10, 0, 6));
        liste.setPreferredSize(new Dimension(60, 50));
        liste.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton b = new JButton(Icones.chevronBas(14, UITheme.TEXTE));
                b.setContentAreaFilled(false);
                b.setBorderPainted(false);
                b.setFocusPainted(false);
                b.setOpaque(false);
                return b;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                // fond déjà peint, arrondi
            }
        });
        liste.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean focus) {
                JLabel c = (JLabel) super.getListCellRendererComponent(l, v, i, sel, false);
                c.setBorder(new EmptyBorder(8, 8, 8, 8));
                c.setOpaque(i >= 0);
                if (i >= 0) {
                    c.setBackground(sel ? UITheme.LIME : Color.WHITE);
                    c.setForeground(UITheme.TEXTE);
                }
                return c;
            }
        });
        return liste;
    }

    /** Zone de texte sur plusieurs lignes (description pour le conducteur). */
    public static JComponent zone(String indication, Color fond, int lignes) {
        JTextArea zone = new JTextArea(lignes, 20) {
            @Override
            protected void paintComponent(Graphics g0) {
                super.paintComponent(g0);
                if (getText().isEmpty()) {
                    Graphics2D g = UITheme.lisse(g0);
                    g.setColor(new Color(0x8C8D88));
                    g.setFont(getFont());
                    g.drawString(indication, getInsets().left, getInsets().top + g.getFontMetrics().getAscent());
                    g.dispose();
                }
            }
        };
        zone.setLineWrap(true);
        zone.setWrapStyleWord(true);
        zone.setOpaque(false);
        zone.setFont(UITheme.texte(15, false));
        zone.setBorder(new EmptyBorder(14, 16, 14, 16));
        Carte carte = new Carte(fond).rayon(16);
        carte.add(zone);
        return carte;
    }

    // ---------- Implémentations ----------

    /** Dessin commun : fond arrondi, bord noir quand le champ a le focus, indication grise. */
    private static void peindre(JComponent c, Graphics g0, Color fond, boolean vide, String indication, Icon icone) {
        Graphics2D g = UITheme.lisse(g0);
        g.setColor(fond);
        g.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 16, 16);
        if (c.hasFocus()) {
            g.setColor(UITheme.NOIR);
            g.setStroke(new BasicStroke(1.6f));
            g.drawRoundRect(1, 1, c.getWidth() - 3, c.getHeight() - 3, 16, 16);
        }
        if (vide && indication != null) {
            g.setColor(new Color(0x8C8D88));
            g.setFont(c.getFont());
            FontMetrics fm = g.getFontMetrics();
            g.drawString(indication, c.getInsets().left, (c.getHeight() + fm.getAscent() - fm.getDescent()) / 2);
        }
        if (icone != null) {
            icone.paintIcon(c, g, c.getWidth() - icone.getIconWidth() - 16, (c.getHeight() - icone.getIconHeight()) / 2);
        }
        g.dispose();
    }

    private static void preparer(JTextField champ) {
        champ.setOpaque(false);
        champ.setFont(UITheme.texte(15, false));
        champ.setForeground(UITheme.TEXTE);
        champ.setCaretColor(UITheme.TEXTE);
        champ.setBorder(new EmptyBorder(0, 16, 0, 16));
        // largeur indicative faible : le champ s'étire selon la place disponible
        champ.setPreferredSize(new Dimension(60, 50));
        champ.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                champ.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                champ.repaint();
            }
        });
    }

    public static class Texte extends JTextField {
        private final String indication;
        private final Color fond;
        private Icon icone;

        Texte(String indication, Color fond) {
            this.indication = indication;
            this.fond = fond;
            preparer(this);
        }

        /** Icône affichée à droite (calendrier, horloge...). */
        public Texte icone(Icon icone) {
            this.icone = icone;
            setBorder(new EmptyBorder(0, 16, 0, 44));
            return this;
        }

        public Texte gras() {
            setFont(UITheme.texte(15, true));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            peindre(this, g, fond, getText().isEmpty(), indication, icone);
            super.paintComponent(g);
        }
    }

    public static class MotDePasse extends JPasswordField {
        private final Color fond;

        MotDePasse(Color fond) {
            this.fond = fond;
            preparer(this);
            setEchoChar('•');
        }

        public String valeur() {
            return new String(getPassword());
        }

        @Override
        protected void paintComponent(Graphics g) {
            peindre(this, g, fond, false, null, null);
            super.paintComponent(g);
        }
    }
}
