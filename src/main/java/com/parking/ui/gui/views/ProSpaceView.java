package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/** Espace pro (maquette p.14) : profils de professionnels et simulateur de revenus. */
public class ProSpaceView extends JPanel {
    private static final String[][] PROFILS = {
            {"S", "Stade", "Ouvrez votre parking aux supporters les soirs de match et aux riverains en semaine."},
            {"H", "Hôtel", "Proposez les places libres en journée, quand vos clients sont partis, et gardez la priorité le soir."},
            {"E", "Entreprise", "Louez le parking de vos bureaux le soir et le week-end, sans toucher aux places de vos salariés."},
            {"C", "Centre commercial", "Rentabilisez les heures creuses et les nuits, avec des places réservées à votre clientèle."}};

    private int places = 120;
    private final JLabel nombre = new JLabel();
    private final JLabel estimation = new JLabel();
    private final JLabel description = UITheme.paragraphe("", 16.5f, UITheme.TEXTE, 600);

    public ProSpaceView(Consumer<Screen> navigate) {
        setLayout(new BorderLayout());

        // Bandeau photo
        Pile accroche = new Pile();
        JLabel titre = new JLabel("<html>Vos places vides,<br><font color='#DCF247'><b>pleines de vie.</b></font></html>");
        titre.setFont(UITheme.titre(64, false));
        titre.setForeground(Color.WHITE);
        accroche.ajouter(titre);
        accroche.espace(18);
        accroche.ajouter(UITheme.paragraphe("Stades, hôtels, entreprises, centres commerciaux : louez des dizaines de places "
                + "en quelques minutes, sans changer vos habitudes.", 18, new Color(0xEDEDE8), 520));
        PanneauPhoto photo = new PanneauPhoto("as-designed/pro-hero.jpg", 60, false);
        photo.add(new Page.Bande(accroche, null, 52, 52), BorderLayout.CENTER);

        // Deux cartes
        JPanel cartes = new JPanel(new GridLayout(1, 2, 24, 0));
        cartes.setOpaque(false);
        cartes.add(profils());
        cartes.add(simulateur(navigate));

        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(UITheme.FOND);
        page.add(photo, BorderLayout.NORTH);
        page.add(new Page.Bande(cartes, UITheme.FOND, 32, 48), BorderLayout.CENTER);
        add(Page.pleineLargeur(page, UITheme.FOND), BorderLayout.CENTER);
        majSimulation();
    }

    private JComponent profils() {
        JPanel tuiles = UITheme.grille(2, 12);
        Carte[] cartes = new Carte[PROFILS.length];
        JLabel[][] textes = new JLabel[PROFILS.length][2];
        for (int i = 0; i < PROFILS.length; i++) {
            JLabel lettre = UITheme.texte(PROFILS[i][0], 24, true, UITheme.TEXTE);
            JLabel nom = UITheme.texte(PROFILS[i][1], 16.5f, true, UITheme.TEXTE);
            textes[i] = new JLabel[]{lettre, nom};
            Pile p = new Pile();
            p.ajouterCentre(lettre);
            p.espace(4);
            p.ajouterCentre(nom);
            Carte c = new Carte(UITheme.CHAMP).rayon(24).marge(20, 12);
            c.add(p);
            cartes[i] = c;
            int index = i;
            c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            c.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    choisirProfil(index, cartes, textes);
                }
            });
            tuiles.add(c);
        }
        choisirProfil(0, cartes, textes);

        Pile p = new Pile();
        p.ajouter(UITheme.titreSection("Vous êtes...", 23));
        p.espace(16);
        p.ajouter(tuiles);
        p.espace(18);
        p.ajouter(description);
        p.espace(12);
        p.ajouter(UITheme.paragraphe("<ul style='margin-left:16px'>"
                + "<li>Import de toutes vos places d'un coup (fichier CSV)</li>"
                + "<li>Mode événement : ouvrir le parking un soir de match ou de concert</li>"
                + "<li>Places réservées à vos clients ou salariés, le reste en location</li></ul>", 15.5f, UITheme.TEXTE, 560));
        Carte c = new Carte(UITheme.BLANC).rayon(34).marge(26, 24);
        c.add(p);
        return c;
    }

    private void choisirProfil(int index, Carte[] cartes, JLabel[][] textes) {
        for (int i = 0; i < cartes.length; i++) {
            boolean actif = i == index;
            cartes[i].setFond(actif ? UITheme.NOIR : UITheme.CHAMP);
            textes[i][0].setForeground(actif ? UITheme.LIME : UITheme.TEXTE);
            textes[i][1].setForeground(actif ? UITheme.LIME : UITheme.TEXTE);
        }
        description.setText("<html>" + PROFILS[index][2] + "</html>");
        description.revalidate();
    }

    private JComponent simulateur(Consumer<Screen> navigate) {
        Pile p = new Pile();
        JLabel titre = UITheme.titreSection("Simulateur de revenus", 23);
        titre.setForeground(Color.WHITE);
        p.ajouter(titre);
        p.espace(18);
        p.ajouter(UITheme.texte("Places à louer", 15, false, UITheme.TEXTE_SUR_NOIR));
        p.espace(8);
        nombre.setFont(UITheme.titre(46, true));
        nombre.setForeground(Color.WHITE);
        nombre.setHorizontalAlignment(SwingConstants.CENTER);
        nombre.setPreferredSize(new Dimension(130, 60));
        Ligne compteur = new Ligne(8);
        compteur.ajouter(boutonRond(false, () -> changerPlaces(-10)));
        compteur.ajouter(nombre);
        compteur.ajouter(boutonRond(true, () -> changerPlaces(10)));
        p.ajouter(compteur);
        p.espace(18);
        p.ajouter(UITheme.texte("Estimation par mois", 15, false, UITheme.TEXTE_SUR_NOIR));
        estimation.setFont(UITheme.titre(68, true));
        estimation.setForeground(UITheme.LIME);
        p.ajouter(estimation);
        p.espace(6);
        p.ajouter(UITheme.texte("Base : 2,5 €/h, 55 % d’occupation sur 60 h ouvertes par mois. Estimation indicative.",
                13.5f, false, UITheme.TEXTE_SUR_NOIR));
        p.espace(44);
        Ligne actions = new Ligne(12);
        actions.ajouter(new Bouton("Créer mon espace pro", Bouton.Style.LIME).marges(17, 26).taille(17)
                .action(() -> navigate.accept(Screen.EVENTS)));
        actions.ajouter(new Bouton("Importer un CSV", Bouton.Style.SOMBRE).marges(17, 26).taille(17).action(() -> {
            JFileChooser choix = new JFileChooser();
            choix.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Fichier CSV", "csv"));
            if (choix.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                JOptionPane.showMessageDialog(this, "Fichier « " + choix.getSelectedFile().getName()
                        + " » reçu : l'import des places arrive bientôt.", "Importer un CSV", JOptionPane.INFORMATION_MESSAGE);
            }
        }));
        p.ajouter(actions);
        Carte c = new Carte(UITheme.NOIR).rayon(34).marge(26, 24);
        c.add(p);
        return c;
    }

    private void changerPlaces(int delta) {
        places = Math.max(10, Math.min(2000, places + delta));
        majSimulation();
    }

    /** Estimation = places × 2,5 €/h × 55 % × 60 h. */
    private void majSimulation() {
        nombre.setText(String.valueOf(places));
        long euros = Math.round(places * 2.5 * 0.55 * 60);
        estimation.setText(String.format(java.util.Locale.FRANCE, "%,d €", euros).replace(' ', ' ').replace(' ', ' '));
    }

    private static JComponent boutonRond(boolean plus, Runnable action) {
        JButton b = new JButton(plus ? Icones.plus(20, UITheme.NOIR) : Icones.moins(20, Color.WHITE)) {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = UITheme.lisse(g0);
                g.setColor(plus ? UITheme.LIME : new Color(0x2E2F2B));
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
}
