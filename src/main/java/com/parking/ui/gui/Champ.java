package com.parking.ui.gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Champs de saisie arrondis avec texte indicatif gris (placeholder), comme sur les maquettes.
 * Le texte des maquettes (« malek@exemple.fr »...) sert d'indication : le champ reste vide.
 */
public final class Champ {
    private Champ() {
    }

    // ---------- Règles de saisie réutilisables ----------

    /** Même règle que le serveur (AuthService) : quelque chose@domaine.extension. */
    public static final Predicate<String> EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$").asMatchPredicate();
    /** Numéro français : 06 12 34 56 78, 06.12.34.56.78, +33 6 12 34 56 78... */
    public static final Predicate<String> TELEPHONE = t -> t.replaceAll("[\\s.\\-]", "").matches("^(\\+33|0)[1-9]\\d{8}$");
    /** Plaque française, même règle que le serveur (Immatriculation) : AB-123-CD, ou 123-ABC-45 pour une ancienne plaque. */
    public static final Predicate<String> IMMATRICULATION = com.parking.modele.utilisateur.Immatriculation::estValide;
    /** Prénom / nom : lettres, espaces, tirets et apostrophes. */
    public static final Predicate<String> NOM = Pattern.compile("^\\p{L}[\\p{L} '\\-]*$").asMatchPredicate();
    /** Date jj/mm/aaaa qui existe vraiment (pas de 31/02). */
    public static final Predicate<String> DATE = t -> {
        try {
            LocalDate.parse(t, DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT));
            return true;
        } catch (Exception e) {
            return false;
        }
    };
    /** Heure hh:mm. */
    public static final Predicate<String> HEURE = t -> {
        try {
            LocalTime.parse(t);
            return true;
        } catch (Exception e) {
            return false;
        }
    };
    /** Nombre décimal positif, virgule ou point (« 1,80 »). */
    public static final Predicate<String> NOMBRE_POSITIF = t -> {
        try {
            return Double.parseDouble(t.replace(',', '.').replace("€", "").trim()) > 0;
        } catch (NumberFormatException e) {
            return false;
        }
    };

    public static Predicate<String> auMoins(int caracteres) {
        return t -> t.length() >= caracteres;
    }

    /**
     * Vérifie tous les champs d'un formulaire avant l'envoi : chaque champ fautif passe en rouge avec son message,
     * et le premier reçoit le focus. Renvoie true si tout est correct.
     */
    public static boolean verifierTous(Verifiable... champs) {
        Verifiable premierFautif = null;
        for (Verifiable c : champs) {
            if (!c.verifier() && premierFautif == null) {
                premierFautif = c;
            }
        }
        if (premierFautif != null) {
            ((JComponent) premierFautif).requestFocusInWindow();
        }
        return premierFautif == null;
    }

    /** Champ dont on peut contrôler la saisie ; UITheme.champ affiche son message d'erreur sous la saisie. */
    public interface Verifiable {
        /** Contrôle la valeur, affiche ou efface le message d'erreur ; true si la saisie est correcte. */
        boolean verifier();

        boolean aDesRegles();

        /** Message affiché sous le champ (vide tant que la saisie est correcte). */
        JLabel messageErreur();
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
    private static void peindre(JComponent c, Graphics g0, Color fond, boolean vide, String indication, Icon icone,
                                boolean erreur) {
        Graphics2D g = UITheme.lisse(g0);
        g.setColor(fond);
        g.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 16, 16);
        if (erreur || c.hasFocus()) {
            g.setColor(erreur ? UITheme.ROUGE : UITheme.NOIR);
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

    /**
     * Contrôle de saisie partagé par Texte et MotDePasse.
     * - « obligatoire » n'est signalé qu'à l'envoi (pas en parcourant le formulaire avec Tab) ;
     * - les règles de format sont vérifiées dès que l'on quitte le champ ;
     * - une fois en erreur, le message disparaît dès que la saisie redevient correcte.
     */
    private static final class Controle {
        private record Regle(Predicate<String> test, String message) {
        }

        private final JTextField champ;
        private final Supplier<String> valeur;
        private final List<Regle> regles = new ArrayList<>();
        private final JLabel message = new JLabel(" ");
        private String obligatoire;
        private boolean enErreur;

        Controle(JTextField champ, Supplier<String> valeur) {
            this.champ = champ;
            this.valeur = valeur;
            message.setFont(UITheme.texte(13, false));
            message.setForeground(UITheme.ROUGE);
            champ.addFocusListener(new FocusAdapter() {
                @Override
                public void focusLost(FocusEvent e) {
                    if (aDesRegles() && (enErreur || !valeur.get().isBlank())) {
                        verifier();
                    }
                }
            });
            champ.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                private void maj() {
                    if (enErreur) {
                        verifier();
                    }
                }

                public void insertUpdate(javax.swing.event.DocumentEvent e) { maj(); }
                public void removeUpdate(javax.swing.event.DocumentEvent e) { maj(); }
                public void changedUpdate(javax.swing.event.DocumentEvent e) { maj(); }
            });
        }

        boolean aDesRegles() {
            return obligatoire != null || !regles.isEmpty();
        }

        void ajouter(Predicate<String> test, String message) {
            regles.add(new Regle(test, message));
        }

        boolean verifier() {
            String v = valeur.get().trim();
            String erreur = null;
            if (v.isEmpty()) {
                erreur = obligatoire;
            } else {
                for (Regle r : regles) {
                    if (!r.test().test(v)) {
                        erreur = r.message();
                        break;
                    }
                }
            }
            enErreur = erreur != null;
            message.setText(enErreur ? erreur : " ");
            champ.repaint();
            return !enErreur;
        }
    }

    public static class Texte extends JTextField implements Verifiable {
        private final String indication;
        private final Color fond;
        private final Controle controle;
        private Icon icone;

        Texte(String indication, Color fond) {
            this.indication = indication;
            this.fond = fond;
            preparer(this);
            controle = new Controle(this, this::getText);
        }

        /** Champ à remplir obligatoirement ; le message s'affiche s'il est vide à l'envoi. */
        public Texte obligatoire(String message) {
            controle.obligatoire = message;
            return this;
        }

        /** Règle de format, vérifiée seulement si le champ n'est pas vide (ex : Champ.EMAIL). */
        public Texte regle(Predicate<String> test, String message) {
            controle.ajouter(test, message);
            return this;
        }

        @Override
        public boolean verifier() {
            return controle.verifier();
        }

        @Override
        public boolean aDesRegles() {
            return controle.aDesRegles();
        }

        @Override
        public JLabel messageErreur() {
            return controle.message;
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
            peindre(this, g, fond, getText().isEmpty(), indication, icone, controle.enErreur);
            super.paintComponent(g);
        }
    }

    public static class MotDePasse extends JPasswordField implements Verifiable {
        private final Color fond;
        private final Controle controle;

        MotDePasse(Color fond) {
            this.fond = fond;
            preparer(this);
            setEchoChar('•');
            controle = new Controle(this, this::valeur);
        }

        public MotDePasse obligatoire(String message) {
            controle.obligatoire = message;
            return this;
        }

        public MotDePasse regle(Predicate<String> test, String message) {
            controle.ajouter(test, message);
            return this;
        }

        @Override
        public boolean verifier() {
            return controle.verifier();
        }

        @Override
        public boolean aDesRegles() {
            return controle.aDesRegles();
        }

        @Override
        public JLabel messageErreur() {
            return controle.message;
        }

        public String valeur() {
            return new String(getPassword());
        }

        @Override
        protected void paintComponent(Graphics g) {
            peindre(this, g, fond, false, null, null, controle.enErreur);
            super.paintComponent(g);
        }
    }
}
