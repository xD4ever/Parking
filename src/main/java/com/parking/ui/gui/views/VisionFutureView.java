package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.function.Consumer;

/**
 * Vision future (maquette p.17, hors périmètre du TP) : choisir son étage et sa place exacte, en option payante.
 */
public class VisionFutureView extends JPanel {
    private String placeChoisie = "B8";
    private final Bouton reserver = new Bouton("", Bouton.Style.LIME).marges(19, 26).taille(17);

    public VisionFutureView(Consumer<Screen> navigate) {
        setLayout(new BorderLayout());

        JLabel bandeau = UITheme.texte("<html><font color='#DCF247'><b>VISION FUTURE</b></font>&nbsp;&nbsp; Hors périmètre du TP : "
                + "choisir l'étage et sa place exacte, en option payante comme un siège d'avion.</html>", 15.5f, false, Color.WHITE);
        Carte carteBandeau = new Carte(null).rayon(22).pointille(UITheme.LIME).marge(14, 18);
        carteBandeau.add(bandeau);

        JPanel colonnes = new JPanel(new BorderLayout(24, 0));
        colonnes.setOpaque(false);
        JPanel gauche = new JPanel(new BorderLayout());
        gauche.setOpaque(false);
        gauche.add(etages(), BorderLayout.NORTH);
        colonnes.add(gauche, BorderLayout.WEST);
        JPanel droite = new JPanel(new BorderLayout());
        droite.setOpaque(false);
        droite.add(plan(navigate), BorderLayout.NORTH);
        colonnes.add(droite, BorderLayout.CENTER);

        Pile p = new Pile();
        p.ajouter(carteBandeau);
        p.espace(22);
        p.ajouter(colonnes);
        add(Page.defilante(p, UITheme.NOIR, 26, 48), BorderLayout.CENTER);
        majBouton();
    }

    private void majBouton() {
        reserver.setText("Réserver " + placeChoisie + " · 8,50 €");
    }

    // ---------- Choix de l'étage ----------

    private JComponent etages() {
        Pile p = new Pile();
        JLabel titre = new JLabel("<html><nobr>Choisis <b>ton étage</b></nobr></html>");
        titre.setFont(UITheme.titre(40, false));
        titre.setForeground(Color.WHITE);
        p.ajouter(titre);
        p.espace(4);
        p.ajouter(UITheme.texte("Parking Gare · 3 niveaux souterrains", 15.5f, false, UITheme.TEXTE_SUR_NOIR));
        p.espace(10);
        Niveaux niveaux = new Niveaux();
        p.ajouter(niveaux);
        p.espace(8);

        Selecteur choixNiveau = new Selecteur(Bouton.Style.LIME, Bouton.Style.SOMBRE_PLEIN);
        JPanel boutons = UITheme.grille(3, 10);
        String[][] etages = {{"-1", "3 libres"}, {"-2", "14 libres"}, {"-3", "8 libres"}};
        for (String[] e : etages) {
            Bouton b = choixNiveau.ajouter("<html><center>" + e[0] + "<br><font size='3'>" + e[1] + "</font></center></html>")
                    .rayon(20).marges(10, 8).taille(15.5f);
            boutons.add(b);
        }
        choixNiveau.auChangement(i -> {
            niveaux.selection = i;
            niveaux.repaint();
        });
        choixNiveau.choisir(1);
        p.ajouter(boutons);
        p.espace(22);
        p.ajouter(UITheme.texte("Je préfère une place...", 16.5f, true, Color.WHITE));
        p.espace(12);
        Selecteur preference = new Selecteur(Bouton.Style.LIME, Bouton.Style.SOMBRE);
        Ligne ligne1 = new Ligne(10);
        ligne1.ajouter(preference.ajouter("Près de l'ascenseur").marges(12, 16).taille(15));
        ligne1.ajouter(preference.ajouter("Près de la sortie piétons").marges(12, 16).taille(15));
        Ligne ligne2 = new Ligne(10);
        ligne2.ajouter(preference.ajouter("Avec borne").marges(12, 16).taille(15));
        p.ajouter(ligne1);
        p.espace(10);
        p.ajouter(ligne2);

        Carte c = new Carte(UITheme.SOMBRE_CARTE).rayon(34).marge(26, 24);
        c.add(p);
        c.largeur(426);
        return c;
    }

    // ---------- Plan de l'allée ----------

    private JComponent plan(Consumer<Screen> navigate) {
        Ligne titre = new Ligne(10);
        JLabel nom = UITheme.titreSection("Niveau -2 · allée B", 27);
        nom.setForeground(Color.WHITE);
        titre.ajouter(nom);
        titre.pousser();
        titre.ajouter(UITheme.texte("ENTRÉE ↓ · SORTIE →", 14, false, UITheme.TEXTE_SUR_NOIR));

        PlanAllee plan = new PlanAllee();

        Ligne legende = new Ligne(20);
        legende.ajouter(legende("Occupée", 0));
        legende.ajouter(legende("Borne", 1));
        legende.ajouter(legende("Ta place", 2));

        Pile libelles = new Pile();
        libelles.ajouter(UITheme.texte("Stationnement 3 h × 2,50 €", 16.5f, false, Color.WHITE));
        libelles.espace(6);
        libelles.ajouter(UITheme.texte("Choix de la place exacte (option)", 16.5f, false, Color.WHITE));
        Pile montants = new Pile();
        montants.ajouterDroite(UITheme.texte("7,50 €", 16.5f, false, Color.WHITE));
        montants.espace(6);
        montants.ajouterDroite(UITheme.texte("+ 1,00 €", 16.5f, true, UITheme.LIME));
        reserver.action(() -> {
            JOptionPane.showMessageDialog(this, "Option bientôt disponible : la place " + placeChoisie
                    + " t'est réservée dans la démo.", "Vision future", JOptionPane.INFORMATION_MESSAGE);
            navigate.accept(Screen.RESERVATIONS);
        });
        Ligne total = new Ligne(20);
        total.ajouterEtire(libelles);
        total.ajouter(montants);
        total.ajouter(reserver);
        Carte carteTotal = new Carte(UITheme.NOIR).rayon(24).marge(18, 20);
        carteTotal.add(total);

        Pile p = new Pile();
        p.ajouter(titre);
        p.espace(12);
        p.ajouter(plan);
        p.espace(14);
        p.ajouter(legende);
        p.espace(16);
        p.ajouter(carteTotal);
        Carte c = new Carte(UITheme.SOMBRE_CARTE).rayon(34).marge(24, 24);
        c.add(p);
        return c;
    }

    private static JComponent legende(String texte, int type) {
        JLabel l = UITheme.texte(texte, 15, false, UITheme.TEXTE_SUR_NOIR);
        l.setIconTextGap(8);
        l.setIcon(new Icon() {
            public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = UITheme.lisse(g0);
                if (type == 0) {
                    UITheme.hachures(g, x, y, 16, 16, UITheme.NOIR, UITheme.LIME, 8);
                } else if (type == 1) {
                    g.setColor(UITheme.LIME);
                    g.setStroke(new BasicStroke(1.8f));
                    g.drawOval(x + 1, y + 1, 14, 14);
                } else {
                    g.setColor(UITheme.LIME);
                    g.fillRoundRect(x, y, 16, 16, 4, 4);
                }
                g.dispose();
            }

            public int getIconWidth() { return 16; }

            public int getIconHeight() { return 16; }
        });
        return l;
    }

    /** Trois plateaux superposés vus en perspective ; le niveau choisi est en lime. */
    private static class Niveaux extends JComponent {
        int selection = 1;

        Niveaux() {
            setPreferredSize(new Dimension(360, 320));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = UITheme.lisse(g0);
            int cx = getWidth() / 2;
            for (int i = 0; i < 3; i++) {
                int cy = 70 + i * 92;
                boolean actif = i == selection;
                Path2D losange = new Path2D.Double();
                losange.moveTo(cx, cy - 62);
                losange.lineTo(cx + 142, cy);
                losange.lineTo(cx, cy + 62);
                losange.lineTo(cx - 142, cy);
                losange.closePath();
                if (actif) {
                    g.setColor(new Color(220, 242, 71, 40));
                    g.setStroke(new BasicStroke(18, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(losange);
                }
                g.setColor(actif ? UITheme.LIME : new Color(0x1F1F1D));
                g.fill(losange);
                g.setColor(actif ? new Color(0xB8CC34) : new Color(0x3A3B36));
                g.setStroke(new BasicStroke(1.2f));
                g.draw(losange);
                // lignes de places
                Shape clip = g.getClip();
                g.clip(losange);
                for (int k = -4; k <= 4; k++) {
                    g.drawLine(cx - 142 + k * 32, cy - 70, cx + k * 32, cy + 70);
                }
                g.setClip(clip);
            }
            g.dispose();
        }
    }

    /** Plan de l'allée B : places hachurées (occupées), borne, ascenseur, sortie piétons, ta place. */
    private class PlanAllee extends JComponent {
        // ligne du haut puis ligne du bas ; "X" = occupée, "" = libre, autre = nom
        private final String[] haut = {"X", "B2", "B3", "X", "B5", "B6"};
        private final String[] bas = {"B7", "B8", "ASC", "X", "B11", "SORTIE"};

        PlanAllee() {
            setPreferredSize(new Dimension(600, 300));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int col = e.getX() * 6 / getWidth();
                    String[] rangee = e.getY() < getHeight() / 2 ? haut : bas;
                    String place = rangee[Math.min(col, 5)];
                    if (place.startsWith("B")) {
                        placeChoisie = place;
                        majBouton();
                        repaint();
                    }
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = UITheme.lisse(g0);
            int w = getWidth();
            int lc = w / 6;
            int hc = 104;
            int yHaut = 0;
            int yBas = getHeight() - hc;
            Stroke pointille = new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{4, 4}, 0);
            g.setColor(new Color(0x3A3B36));
            g.setStroke(pointille);
            g.drawLine(0, yHaut, w, yHaut);
            g.drawLine(0, yHaut + hc + 18, w, yHaut + hc + 18);
            g.drawLine(0, yBas - 18, w, yBas - 18);
            for (int i = 1; i < 6; i++) {
                g.drawLine(i * lc, yHaut, i * lc, yHaut + hc + 18);
                g.drawLine(i * lc, yBas - 18, i * lc, getHeight());
            }
            // flèches de circulation
            g.setColor(UITheme.LIME);
            g.setFont(UITheme.texte(18, false));
            int yFleches = getHeight() / 2 + 6;
            for (int i = 0; i < 5; i++) {
                g.drawString("→", w / 2 - 70 + i * 32, yFleches);
            }
            for (int i = 0; i < 6; i++) {
                dessinerPlace(g, haut[i], i * lc, yHaut, lc, hc, true);
                dessinerPlace(g, bas[i], i * lc, yBas, lc, hc, false);
            }
            g.dispose();
        }

        private void dessinerPlace(Graphics2D g, String nom, int x, int y, int w, int h, boolean enHaut) {
            g.setFont(UITheme.texte(13.5f, false));
            if (nom.equals("X")) {
                UITheme.hachures(g, x, y, w, h, UITheme.NOIR, UITheme.LIME, 28);
                return;
            }
            if (nom.equals("ASC")) {
                g.setColor(new Color(0x262624));
                g.fillRect(x, y, w, h);
                Icones.ascenseur(18, Color.WHITE).paintIcon(this, g, x + w / 2 - 50, y + h / 2 - 9);
                g.setColor(Color.WHITE);
                g.setFont(UITheme.texte(15.5f, true));
                g.drawString("Ascenseur", x + w / 2 - 24, y + h / 2 + 6);
                return;
            }
            if (nom.equals("SORTIE")) {
                g.setColor(new Color(0xD8D9D3));
                g.setFont(UITheme.texte(15, true));
                FontMetrics fm = g.getFontMetrics();
                g.drawString("Sortie piétons", x + (w - fm.stringWidth("Sortie piétons")) / 2, y + h / 2 + 5);
                return;
            }
            if (nom.equals(placeChoisie)) {
                g.setColor(UITheme.LIME);
                g.fillRect(x, y, w, h);
                g.setColor(UITheme.NOIR);
                g.setFont(UITheme.texte(16, true));
                FontMetrics fm = g.getFontMetrics();
                g.drawString(nom, x + (w - fm.stringWidth(nom)) / 2, y + h / 2);
                g.setFont(UITheme.texte(13, true));
                fm = g.getFontMetrics();
                g.drawString("ta place", x + (w - fm.stringWidth("ta place")) / 2, y + h / 2 + 18);
                return;
            }
            if (nom.equals("B3")) {
                g.setColor(UITheme.LIME);
                g.setStroke(new BasicStroke(1.8f));
                g.drawOval(x + w / 2 - 19, y + 20, 38, 38);
                Icones.eclair(18, UITheme.LIME).paintIcon(this, g, x + w / 2 - 9, y + 30);
                g.setColor(UITheme.TEXTE_SUR_NOIR);
                g.drawString(nom, x + w / 2 - 9, y + 78);
                return;
            }
            g.setColor(UITheme.TEXTE_SUR_NOIR);
            g.drawString(nom, x + 10, enHaut ? y + h - 4 : y + h - 10);
        }
    }
}
