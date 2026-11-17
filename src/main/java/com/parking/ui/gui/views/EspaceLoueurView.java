package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/** Espace loueur (maquette p.13) : revenus, graphique par mois et liste des places. */
public class EspaceLoueurView extends JPanel implements Router.Rafraichissable {
    private static final String[] MOIS = {"juin", "juil.", "août", "sept.", "oct.", "nov."};
    private static final double[] REVENUS_MOIS = {40, 56, 35, 72, 64, 86.5};

    private final Consumer<Screen> navigate;
    private final JPanel conteneur = new JPanel(new BorderLayout());

    public EspaceLoueurView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout());
        conteneur.setOpaque(false);
        add(Page.defilante(conteneur, UITheme.FOND, 30, 48), BorderLayout.CENTER);
        rafraichir();
    }

    /** Reconstruit l'écran (le menu de gauche affiche l'utilisateur connecté). */
    @Override
    public void rafraichir() {
        JPanel corps = new JPanel(new BorderLayout(28, 0));
        corps.setOpaque(false);
        JPanel menu = new JPanel(new BorderLayout());
        menu.setOpaque(false);
        menu.add(new MenuCompte(navigate, Screen.LOUEUR), BorderLayout.NORTH);
        corps.add(menu, BorderLayout.WEST);
        corps.add(contenu(), BorderLayout.CENTER);
        conteneur.removeAll();
        conteneur.add(corps);
        conteneur.revalidate();
        conteneur.repaint();
    }

    private JComponent contenu() {
        Pile p = new Pile();
        Ligne titre = new Ligne(10);
        titre.ajouter(UITheme.titrePage("Espace", "loueur"));
        titre.pousser();
        titre.ajouter(new Bouton("+ Ajouter une place", Bouton.Style.NOIR).marges(15, 24).taille(16.5f)
                .action(() -> navigate.accept(Screen.ADD_PLACE)));
        p.ajouter(titre);
        p.espace(20);
        p.ajouter(UITheme.grille(4, 14,
                statistique("Revenus totaux", "412,60 €", true),
                statistique("Ce mois-ci", "86,50 €", false),
                statistique("Réservations à venir", "3", false),
                statistique("Taux d'occupation", "41 %", false)));
        p.espace(18);

        Pile graphique = new Pile();
        graphique.ajouter(UITheme.titreSection("Revenus par mois", 21));
        graphique.espace(14);
        graphique.ajouter(new Histogramme());
        Carte carteGraphique = new Carte(UITheme.BLANC).marge(24, 22, 18, 22);
        carteGraphique.add(graphique);
        p.ajouter(carteGraphique);
        p.espace(18);

        Tableau places = new Tableau("Mes places", new double[]{0.15, 0.3, 0.16, 0.15, 0.24}, false,
                "Place", "Parking", "Type", "Tarif", "Statut");
        places.ajouterLigne(Tableau.cellule("Place 3", true), Tableau.cellule("Résidence Les Tilleuls", false),
                Tableau.cellule("Standard", false), Tableau.cellule("1,80 €/h", false), new Etiquette("Active", Etiquette.Style.LIME));
        places.ajouterLigne(Tableau.cellule("Place 4", true), Tableau.cellule("Résidence Les Tilleuls", false),
                Tableau.cellule("Électrique", false), Tableau.cellule("2,40 €/h", false), new Etiquette("En vérification", Etiquette.Style.CONTOUR));
        p.ajouter(places);
        return p;
    }

    /** Carte de chiffre clé ; la première est noire avec un grand chiffre fin. */
    static JComponent statistique(String libelle, String valeur, boolean sombre) {
        Pile p = new Pile();
        p.ajouter(UITheme.texte(libelle, 14.5f, false, sombre ? UITheme.TEXTE_SUR_NOIR : UITheme.TEXTE_DOUX));
        p.espace(8);
        JLabel v = new JLabel(valeur);
        v.setFont(sombre ? UITheme.titre(46, false) : UITheme.titre(34, true));
        v.setForeground(sombre ? Color.WHITE : UITheme.TEXTE);
        p.ajouter(v);
        Carte c = new Carte(sombre ? UITheme.NOIR : UITheme.BLANC).marge(20, 20, 22, 20);
        c.add(p);
        return c;
    }

    /** Histogramme des revenus : barres grises, le mois en cours en noir. */
    private static class Histogramme extends JComponent {
        Histogramme() {
            setPreferredSize(new Dimension(600, 210));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = UITheme.lisse(g0);
            int n = MOIS.length;
            int ecart = 18;
            int largeur = (getWidth() - ecart * (n - 1)) / n;
            int hauteurMax = getHeight() - 34;
            double max = 0;
            for (double v : REVENUS_MOIS) {
                max = Math.max(max, v);
            }
            g.setFont(UITheme.texte(14, false));
            FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i < n; i++) {
                boolean courant = i == n - 1;
                int h = (int) (hauteurMax * REVENUS_MOIS[i] / max);
                int x = i * (largeur + ecart);
                g.setColor(courant ? UITheme.NOIR : UITheme.GRIS_BARRE);
                g.fillRoundRect(x, hauteurMax - h, largeur, h, 14, 14);
                g.setColor(courant ? UITheme.TEXTE : UITheme.TEXTE_DOUX);
                g.setFont(UITheme.texte(14, courant));
                fm = g.getFontMetrics();
                g.drawString(MOIS[i], x + (largeur - fm.stringWidth(MOIS[i])) / 2, getHeight() - 6);
            }
            g.dispose();
        }
    }
}
