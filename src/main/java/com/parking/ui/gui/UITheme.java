package com.parking.ui.gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.net.URL;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Charte graphique Garéo (couleurs, polices) et petites fabriques de composants.
 * Les couleurs sont relevées directement sur les maquettes PDF.
 */
public final class UITheme {
    // ---------- Couleurs ----------
    public static final Color NOIR = new Color(0x0E0E0E);
    public static final Color FOND = new Color(0xE8E9E4);        // fond des pages claires
    public static final Color LIME = new Color(0xDCF247);        // couleur d'accent
    public static final Color LIME_PALE = new Color(0xF4F8D5);
    public static final Color BLANC = Color.WHITE;
    public static final Color CHAMP = new Color(0xE8E9E4);       // champ sur carte blanche
    public static final Color GRIS_BARRE = new Color(0xD8D9D3);
    public static final Color GRIS_TAG = new Color(0xEDEDE8);
    public static final Color TEXTE = NOIR;
    public static final Color TEXTE_DOUX = new Color(0x666762);
    public static final Color LIBELLE = new Color(0x52534F);
    public static final Color TEXTE_SUR_NOIR = new Color(0xB9BAB4);
    public static final Color LIGNE = new Color(0xE6E6E1);
    public static final Color ROUGE = new Color(0xAC4C38);
    public static final Color VERT = new Color(0x3A5001);
    public static final Color ORANGE = new Color(0x7D3501);
    public static final Color SAUMON = new Color(0xFF9D80);
    public static final Color SOMBRE_CARTE = new Color(0x1A1A19);
    public static final Color SOMBRE_CARTE_2 = new Color(0x1F1F1D);
    public static final Color SOMBRE_BORD = new Color(0x34352F);

    // Anciens noms gardés pour compatibilité
    public static final Color BLACK = NOIR;
    public static final Color CREAM = FOND;
    public static final Color MUTED = TEXTE_DOUX;
    public static final Color TEAL = LIME;

    // ---------- Polices ----------
    /** Police des titres (géométrique) et police du texte courant, choisies parmi celles installées. */
    public static final String POLICE_TITRE = premierePolice("Urbanist", "Outfit", "Century Gothic", "Futura", "SansSerif");
    public static final String POLICE_TEXTE = premierePolice("Inter", "Segoe UI", "Helvetica Neue", "Arial", "SansSerif");

    private UITheme() {
    }

    public static Font titre(float taille, boolean gras) {
        return new Font(POLICE_TITRE, gras ? Font.BOLD : Font.PLAIN, Math.round(taille));
    }

    public static Font texte(float taille, boolean gras) {
        return new Font(POLICE_TEXTE, gras ? Font.BOLD : Font.PLAIN, Math.round(taille));
    }

    private static String premierePolice(String... noms) {
        List<String> installees = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String nom : noms) {
            if (installees.contains(nom)) {
                return nom;
            }
        }
        return "SansSerif";
    }

    /** Réglages globaux de Swing (police par défaut, couleurs de sélection...). */
    public static void apply() {
        UIManager.put("Panel.background", FOND);
        UIManager.put("Label.font", texte(14, false));
        UIManager.put("Label.foreground", TEXTE);
        UIManager.put("Button.font", texte(14, true));
        UIManager.put("TextField.font", texte(15, false));
        UIManager.put("PasswordField.font", texte(15, false));
        UIManager.put("TextArea.font", texte(15, false));
        UIManager.put("ComboBox.font", texte(15, false));
        UIManager.put("TextField.selectionBackground", LIME);
        UIManager.put("ToolTip.font", texte(12, false));
        UIManager.put("OptionPane.messageFont", texte(14, false));
        UIManager.put("OptionPane.buttonFont", texte(13, true));
    }

    // ---------- Textes ----------

    /** Titre de page sur deux graisses, comme « Profil <b>et véhicules</b> ». */
    public static JLabel titrePage(String fin, String gras) {
        return titrePage(fin, gras, 44, TEXTE);
    }

    public static JLabel titrePage(String fin, String gras, float taille, Color couleur) {
        JLabel l = new JLabel("<html><nobr>" + point(fin) + (gras.isEmpty() ? "" : " <b>" + point(gras) + "</b>") + "</nobr></html>");
        l.setFont(titre(taille, false));
        l.setForeground(couleur);
        return l;
    }

    public static JLabel titreSection(String texte, float taille) {
        JLabel l = new JLabel(texte.contains("·") ? "<html><nobr>" + point(texte) + "</nobr></html>" : texte);
        l.setFont(titre(taille, true));
        l.setForeground(TEXTE);
        return l;
    }

    /** Le « · » de la police des titres est mal espacé : on le dessine avec la police du texte. */
    public static String point(String texte) {
        return texte.replace("·", "<font face='" + POLICE_TEXTE + "'>·</font>");
    }

    public static JLabel texte(String texte, float taille, boolean gras, Color couleur) {
        JLabel l = new JLabel(texte);
        l.setFont(texte(taille, gras));
        l.setForeground(couleur);
        return l;
    }

    /** Texte sur plusieurs lignes, qui passe à la ligne selon la place (au plus largeurMax pixels). */
    public static JLabel paragraphe(String texte, float taille, Color couleur, int largeurMax) {
        return new Paragraphe(texte, taille, couleur, largeurMax);
    }

    /** Petit sur-titre en majuscules espacées (« PARKING ENTRE PARTICULIERS... »). */
    public static JLabel surTitre(String texte, Color couleur) {
        JLabel l = new JLabel(espacer(texte.toUpperCase()));
        l.setFont(texte(12.5f, true));
        l.setForeground(couleur);
        return l;
    }

    private static String espacer(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            b.append(c).append(c == ' ' ? "  " : " ");
        }
        return b.toString().trim();
    }

    /** Libellé de champ avec l'astérisque rouge des champs obligatoires. */
    public static JLabel libelle(String texte, boolean obligatoire) {
        JLabel l = new JLabel("<html><nobr>" + texte + (obligatoire ? " <font color='#AC4C38'>*</font>" : "") + "</nobr></html>");
        l.setFont(texte(13, true));
        l.setForeground(LIBELLE);
        return l;
    }

    /** « * Champ obligatoire » */
    public static JLabel mentionObligatoire(String texte) {
        JLabel l = new JLabel("<html><font color='#AC4C38'>*</font> " + texte + "</html>");
        l.setFont(texte(13, false));
        l.setForeground(TEXTE_DOUX);
        return l;
    }

    /** Lien souligné cliquable. */
    public static JLabel lien(String texte, float taille, Color couleur, Runnable action) {
        JLabel l = new JLabel("<html><u>" + texte + "</u></html>");
        l.setFont(texte(taille, true));
        l.setForeground(couleur);
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        l.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                action.run();
            }
        });
        return l;
    }

    // ---------- Composants ----------

    public static Bouton bouton(String texte, Bouton.Style style) {
        return new Bouton(texte, style);
    }

    /** Compatibilité avec l'ancien code : primaire = noir/lime, sinon contour. */
    public static JButton button(String texte, boolean primaire) {
        return new Bouton(texte, primaire ? Bouton.Style.NOIR : Bouton.Style.CONTOUR);
    }

    public static Carte carte(Color fond, int marge) {
        Carte c = new Carte(fond);
        c.setBorder(new EmptyBorder(marge, marge, marge, marge));
        return c;
    }

    /** Champ avec son libellé au-dessus. */
    public static Pile champ(String libelle, boolean obligatoire, JComponent saisie) {
        Pile p = new Pile();
        p.ajouter(libelle(libelle, obligatoire));
        p.espace(8);
        p.ajouter(saisie);
        // message d'erreur sous le champ (place réservée pour que le formulaire ne saute pas)
        if (saisie instanceof Champ.Verifiable v && v.aDesRegles()) {
            p.espace(5);
            p.ajouter(v.messageErreur());
        }
        return p;
    }

    /** Grille de colonnes de même largeur. */
    public static JPanel grille(int colonnes, int ecart, Component... elements) {
        JPanel p = new JPanel(new GridLayout(0, colonnes, ecart, ecart));
        p.setOpaque(false);
        for (Component c : elements) {
            p.add(c);
        }
        return p;
    }

    /** Bouton rond « + » (lime) ou « − » (gris foncé), pour les compteurs sur fond noir. */
    public static JComponent boutonRond(boolean plus, Runnable action) {
        JButton b = new JButton(plus ? Icones.plus(20, NOIR) : Icones.moins(20, Color.WHITE)) {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = lisse(g0);
                g.setColor(plus ? LIME : new Color(0x2E2F2B));
                g.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g.dispose();
                super.paintComponent(g0);
            }
        };
        b.setPreferredSize(new Dimension(58, 58));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> action.run());
        return b;
    }

    /** Disque d'initiales (« MZ »). */
    public static JComponent avatar(String initiales, int taille, Color fond, Color texte, boolean anneau) {
        return new JComponent() {
            {
                setPreferredSize(new Dimension(taille, taille));
                setMinimumSize(getPreferredSize());
                setMaximumSize(getPreferredSize());
            }

            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = lisse(g0);
                int marge = anneau ? 4 : 0;
                if (anneau) {
                    g.setColor(fond);
                    g.setStroke(new BasicStroke(2f));
                    g.drawOval(1, 1, taille - 3, taille - 3);
                }
                g.setColor(fond);
                g.fillOval(marge, marge, taille - 2 * marge - 1, taille - 2 * marge - 1);
                g.setColor(texte);
                g.setFont(UITheme.texte(taille * 0.34f, true));
                FontMetrics fm = g.getFontMetrics();
                g.drawString(initiales, (taille - fm.stringWidth(initiales)) / 2, (taille + fm.getAscent() - fm.getDescent()) / 2);
                g.dispose();
            }
        };
    }

    /** Pastille carrée arrondie contenant une icône (cartes de l'accueil, liste des places). */
    public static JComponent pastille(Icon icone, int taille, Color fond, int rayon) {
        return new JComponent() {
            {
                setPreferredSize(new Dimension(taille, taille));
                setMinimumSize(getPreferredSize());
                setMaximumSize(getPreferredSize());
            }

            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = lisse(g0);
                g.setColor(fond);
                g.fillRoundRect(0, 0, taille, taille, rayon, rayon);
                icone.paintIcon(this, g, (taille - icone.getIconWidth()) / 2, (taille - icone.getIconHeight()) / 2);
                g.dispose();
            }
        };
    }

    public static Graphics2D lisse(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        return g;
    }

    /** Bandes diagonales noires et lime (bandeau « chantier »). */
    public static void hachures(Graphics2D g, int x, int y, int largeur, int hauteur, Color fond, Color bande, int pas) {
        Shape ancien = g.getClip();
        g.clipRect(x, y, largeur, hauteur);
        g.setColor(fond);
        g.fillRect(x, y, largeur, hauteur);
        g.setColor(bande);
        for (int i = -hauteur; i < largeur + hauteur; i += pas) {
            Polygon p = new Polygon();
            p.addPoint(x + i, y + hauteur);
            p.addPoint(x + i + pas / 2, y + hauteur);
            p.addPoint(x + i + pas / 2 + hauteur, y);
            p.addPoint(x + i + hauteur, y);
            g.fillPolygon(p);
        }
        g.setClip(ancien);
    }

    // ---------- Images ----------

    private static final Map<String, Image> IMAGES = new HashMap<>();

    /** Charge une image de src/gareo-assets (depuis le classpath ou le dossier du projet). */
    public static Image image(String chemin) {
        return IMAGES.computeIfAbsent(chemin, c -> {
            URL url = UITheme.class.getClassLoader().getResource("gareo-assets/" + c);
            if (url != null) {
                return new ImageIcon(url).getImage();
            }
            File f = new File("src/gareo-assets/" + c);
            return f.isFile() ? new ImageIcon(f.getAbsolutePath()).getImage() : null;
        });
    }

    /** Ancienne méthode : image redimensionnée. */
    public static ImageIcon asset(String chemin, int largeur, int hauteur) {
        Image img = image(chemin);
        return img == null ? new ImageIcon() : new ImageIcon(img.getScaledInstance(largeur, hauteur, Image.SCALE_SMOOTH));
    }

    /** Dessine une image en la recadrant pour remplir entièrement la zone (comme CSS « cover »). */
    public static void dessinerCouvrant(Graphics2D g, Image img, int largeur, int hauteur) {
        if (img == null) {
            g.setColor(NOIR);
            g.fillRect(0, 0, largeur, hauteur);
            return;
        }
        int iw = img.getWidth(null);
        int ih = img.getHeight(null);
        double echelle = Math.max((double) largeur / iw, (double) hauteur / ih);
        int w = (int) Math.ceil(iw * echelle);
        int h = (int) Math.ceil(ih * echelle);
        g.drawImage(img, (largeur - w) / 2, (hauteur - h) / 2, w, h, null);
    }
}
