package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/** Espace pro, mode événement « Soir de match » (maquette p.15), sur fond noir. */
public class EvenementView extends JPanel {
    private static final int[] PLACES = {100, 200, 300};
    private static final int[] PRIX = {6, 8, 10};
    private static final int DEJA_RESERVEES = 140;

    private final Selecteur choixPlaces = new Selecteur(Bouton.Style.LIME, Bouton.Style.SOMBRE_PLEIN);
    private final Selecteur choixPrix = new Selecteur(Bouton.Style.LIME, Bouton.Style.SOMBRE_PLEIN);
    private final Bouton publier = new Bouton("", Bouton.Style.LIME).marges(19, 28).taille(17);
    private final JLabel total = new JLabel();
    private final JLabel recette = new JLabel();
    private final ProgressionHachuree progression = new ProgressionHachuree();

    public EvenementView(Consumer<Screen> navigate) {
        setLayout(new BorderLayout());

        // Bandeau photo
        Pile accroche = new Pile();
        JLabel date = UITheme.surTitre("Samedi 7 nov. · Coup d'envoi 20:00", UITheme.LIME);
        date.setIcon(new Icon() {
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = UITheme.lisse(g);
                g2.setColor(UITheme.LIME);
                g2.fillOval(x, y + 1, 9, 9);
                g2.dispose();
            }

            public int getIconWidth() { return 9; }

            public int getIconHeight() { return 11; }
        });
        date.setIconTextGap(10);
        accroche.ajouter(date);
        accroche.espace(10);
        JLabel titre = new JLabel("<html>Soir de <b>match</b></html>");
        titre.setFont(UITheme.titre(60, false));
        titre.setForeground(Color.WHITE);
        accroche.ajouter(titre);
        PanneauPhoto photo = new PanneauPhoto("as-designed/event-banner.jpg", 40, false);
        photo.add(new Page.Bande(accroche, null, 40, 36), BorderLayout.CENTER);

        // Réglages à gauche, chiffres à droite
        JPanel colonnes = new JPanel(new BorderLayout(24, 0));
        colonnes.setOpaque(false);
        colonnes.add(reglages(), BorderLayout.CENTER);
        JPanel droite = new JPanel(new BorderLayout());
        droite.setOpaque(false);
        droite.add(chiffres(), BorderLayout.NORTH);
        colonnes.add(droite, BorderLayout.EAST);

        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(UITheme.NOIR);
        page.add(photo, BorderLayout.NORTH);
        page.add(new Page.Bande(colonnes, UITheme.NOIR, 28, 48), BorderLayout.CENTER);
        add(Page.pleineLargeur(page, UITheme.NOIR), BorderLayout.CENTER);

        choixPlaces.auChangement(i -> maj());
        choixPrix.auChangement(i -> maj());
        choixPlaces.choisir(1);
        choixPrix.choisir(1);
    }

    private JComponent reglages() {
        // Ouverture aux supporters + interrupteur
        Pile ouverture = new Pile();
        ouverture.ajouter(UITheme.texte("Ouvrir le parking aux supporters", 17.5f, true, Color.WHITE));
        ouverture.espace(3);
        ouverture.ajouter(UITheme.texte("17:30 → 23:30 · réservation obligatoire", 14.5f, false, UITheme.TEXTE_SUR_NOIR));
        Ligne l = new Ligne(10);
        l.ajouterEtire(ouverture);
        l.ajouter(new Interrupteur());
        Carte carteOuverture = new Carte(UITheme.SOMBRE_CARTE).marge(18, 22);
        carteOuverture.add(l);

        // Nombre de places et prix
        Pile choix = new Pile();
        choix.ajouter(UITheme.texte("Places ouvertes", 16.5f, true, Color.WHITE));
        choix.espace(12);
        JPanel lignePlaces = UITheme.grille(3, 10);
        for (int n : PLACES) {
            lignePlaces.add(choixPlaces.ajouter(n + " places").marges(16, 10).taille(16.5f));
        }
        choix.ajouter(lignePlaces);
        choix.espace(18);
        choix.ajouter(UITheme.texte("Prix de la soirée", 16.5f, true, Color.WHITE));
        choix.espace(12);
        JPanel lignePrix = UITheme.grille(3, 10);
        for (int p : PRIX) {
            lignePrix.add(choixPrix.ajouter(p + " €").marges(16, 10).taille(16.5f));
        }
        choix.ajouter(lignePrix);
        Carte carteChoix = new Carte(UITheme.SOMBRE_CARTE).marge(22, 22);
        carteChoix.add(choix);

        publier.action(() -> JOptionPane.showMessageDialog(this, publier.getText().replace("Publier", "Soirée publiée") + ".",
                "Soir de match", JOptionPane.INFORMATION_MESSAGE));

        Pile p = new Pile();
        p.ajouter(carteOuverture);
        p.espace(14);
        p.ajouter(carteChoix);
        p.espace(18);
        p.ajouterNaturel(publier);
        return p;
    }

    private JComponent chiffres() {
        Ligne reservees = new Ligne(6);
        reservees.ajouter(UITheme.texte("Déjà réservées", 15, false, UITheme.TEXTE_SUR_NOIR));
        reservees.pousser();
        JLabel n = new JLabel(String.valueOf(DEJA_RESERVEES));
        n.setFont(UITheme.titre(30, true));
        n.setForeground(Color.WHITE);
        reservees.ajouter(n);
        total.setFont(UITheme.texte(15, false));
        total.setForeground(UITheme.TEXTE_SUR_NOIR);
        reservees.ajouter(total);

        recette.setFont(UITheme.titre(62, true));
        recette.setForeground(UITheme.LIME);

        Pile p = new Pile();
        p.ajouter(reservees);
        p.espace(12);
        p.ajouter(progression);
        p.espace(22);
        p.ajouter(UITheme.texte("Recette prévue", 15, false, UITheme.TEXTE_SUR_NOIR));
        p.ajouter(recette);
        p.espace(14);
        p.ajouter(ligneDetail("Parking Nord (P1)", "60 %"));
        p.espace(8);
        p.ajouter(ligneDetail("Parking Sud (P2)", "35 %"));
        p.espace(8);
        p.ajouter(ligneDetail("Places électriques", "12 / 20"));
        Carte c = new Carte(UITheme.SOMBRE_CARTE).marge(26, 24);
        c.add(p);
        c.largeur(426);
        return c;
    }

    private static JComponent ligneDetail(String libelle, String valeur) {
        return new Ligne(8).ajouter(UITheme.texte(libelle, 15.5f, false, new Color(0xD8D9D3))).pousser()
                .ajouter(UITheme.texte(valeur, 15.5f, false, new Color(0xD8D9D3)));
    }

    /** Recette prévue = places déjà réservées × prix de la soirée. */
    private void maj() {
        int places = PLACES[choixPlaces.getChoix()];
        int prix = PRIX[choixPrix.getChoix()];
        publier.setText("Publier la soirée : " + places + " places à " + prix + " €");
        total.setText(" / " + places);
        recette.setText(String.format(java.util.Locale.FRANCE, "%,d €", DEJA_RESERVEES * prix).replace(' ', ' ').replace(' ', ' '));
        progression.valeur = Math.min(1.0, DEJA_RESERVEES / (double) places);
        progression.repaint();
    }

    /** Barre de progression à rayures lime. */
    private static class ProgressionHachuree extends JComponent {
        double valeur;

        ProgressionHachuree() {
            setPreferredSize(new Dimension(300, 16));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = UITheme.lisse(g0);
            int w = getWidth();
            g.setColor(new Color(0x2E2F2B));
            g.fillRoundRect(0, 0, w, 16, 16, 16);
            int plein = (int) (w * valeur);
            g.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, plein, 16, 16, 16));
            UITheme.hachures(g, 0, 0, plein, 16, UITheme.LIME, new Color(0xB9CC3A), 16);
            g.dispose();
        }
    }

    /** Interrupteur on/off lime. */
    private static class Interrupteur extends JComponent {
        private boolean actif = true;

        Interrupteur() {
            setPreferredSize(new Dimension(72, 40));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    actif = !actif;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = UITheme.lisse(g0);
            g.setColor(actif ? UITheme.LIME : new Color(0x3A3B36));
            g.fillRoundRect(0, 0, 72, 40, 40, 40);
            g.setColor(UITheme.NOIR);
            g.fillOval(actif ? 36 : 4, 4, 32, 32);
            g.dispose();
        }
    }
}
