package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

/** Mes réservations (maquette p.7) : réservation en cours, filtres, historique. */
public class ReservationsView extends JPanel {

    record Resa(String place, String creneau, String vehicule, String montant, String statut) {
    }

    /** Historique de démonstration (identique à la maquette). */
    private static final List<Resa> HISTORIQUE = List.of(
            new Resa("Garage rue Lomprez · Place 3", "Ven. 6 nov. · 08:00 → 12:00", "Peugeot 208", "7,20 €", "EN_ATTENTE"),
            new Resa("Stade Nord · P2", "Sam. 7 nov. · 18:30 → 23:30", "Renault Zoé", "12,50 €", "CONFIRMEE"),
            new Resa("Parking Centre · C02", "Lun. 2 nov. · 10:00 → 12:00", "Peugeot 208", "4,00 €", "TERMINEE"),
            new Resa("Allée privée Saint-Saulve", "Sam. 31 oct. · 14:00 → 16:00", "Renault Zoé", "0,00 €", "ANNULEE"));

    private final Consumer<Screen> navigate;
    private final JPanel zoneTableau = new JPanel(new BorderLayout());

    public ReservationsView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout());
        zoneTableau.setOpaque(false);

        Selecteur filtres = new Selecteur(Bouton.Style.NOIR, Bouton.Style.BLANC);
        Ligne onglets = new Ligne(10);
        for (String f : new String[]{"Toutes", "À venir", "Terminées", "Annulées"}) {
            onglets.ajouter(filtres.ajouter(f).marges(12, 20).taille(15.5f));
        }
        filtres.auChangement(this::afficherTableau);

        Pile p = new Pile();
        p.ajouter(UITheme.titrePage("Mes", "réservations"));
        p.espace(22);
        p.ajouter(enCours());
        p.espace(26);
        p.ajouter(onglets);
        p.espace(16);
        p.ajouter(zoneTableau);
        afficherTableau(0);
        add(Page.defilante(p, UITheme.FOND, 30, 48), BorderLayout.CENTER);
    }

    /** Carte noire de la réservation en cours, avec bandeau hachuré et minuteur. */
    private JComponent enCours() {
        Pile infos = new Pile();
        infos.ajouterNaturel(new Etiquette("Confirmée · en cours", Etiquette.Style.LIME));
        infos.espace(10);
        JLabel nom = UITheme.titreSection("Parking Gare · B14", 28);
        nom.setForeground(Color.WHITE);
        infos.ajouter(nom);
        infos.espace(4);
        infos.ajouter(UITheme.texte("Renault Zoé · aujourd'hui 14:00 → 17:00 · 7,50 €", 15.5f, false, UITheme.TEXTE_SUR_NOIR));

        Ligne temps = new Ligne(8);
        JLabel minuteur = UITheme.texte("2:46", 60, false, Color.WHITE);
        minuteur.setFont(UITheme.titre(60, false));
        temps.ajouter(minuteur);
        JLabel restantes = UITheme.texte("restantes", 16, false, UITheme.TEXTE_SUR_NOIR);
        restantes.setBorder(BorderFactory.createEmptyBorder(18, 0, 0, 0));
        temps.ajouter(restantes);
        Pile chrono = new Pile();
        chrono.ajouter(temps);
        chrono.espace(6);
        chrono.ajouter(new Progression(0.08));

        Ligne actions = new Ligne(10);
        actions.ajouter(new Bouton("Suivi en direct", Bouton.Style.LIME).marges(16, 24).taille(16)
                .action(() -> navigate.accept(Screen.LIVE)));
        actions.ajouter(new Bouton("Annuler", Bouton.Style.SOMBRE).marges(16, 24).taille(16).action(this::annuler));

        Ligne ligne = new Ligne(28);
        ligne.ajouterEtire(infos, 1);
        ligne.ajouterEtire(chrono, 1.25);
        ligne.ajouter(actions);

        Carte c = new CarteHachuree().marge(40, 28, 24, 28);
        c.add(ligne);
        return c;
    }

    private void afficherTableau(int filtre) {
        Tableau t = new Tableau(new double[]{0.27, 0.24, 0.12, 0.085, 0.165, 0.12}, true,
                "Place", "Créneau", "Véhicule", "Montant", "Statut", "");
        for (Resa l : HISTORIQUE) {
            boolean garder = filtre == 0
                    || (filtre == 1 && (l.statut().equals("EN_ATTENTE") || l.statut().equals("CONFIRMEE")))
                    || (filtre == 2 && l.statut().equals("TERMINEE"))
                    || (filtre == 3 && l.statut().equals("ANNULEE"));
            if (garder) {
                t.ajouterLigne(Tableau.cellule(l.place(), true), Tableau.cellule(l.creneau(), false),
                        Tableau.cellule(l.vehicule(), false), Tableau.cellule(l.montant(), false),
                        Etiquette.statut(l.statut()), action(l.statut()));
            }
        }
        zoneTableau.removeAll();
        zoneTableau.add(t);
        zoneTableau.revalidate();
        zoneTableau.repaint();
    }

    /** Lien d'action en fin de ligne selon le statut. */
    private JComponent action(String statut) {
        switch (statut) {
            case "EN_ATTENTE":
                return UITheme.lien("Payer", 15, UITheme.TEXTE, () -> navigate.accept(Screen.DETAIL));
            case "CONFIRMEE":
                return UITheme.lien("Annuler", 15, UITheme.TEXTE, this::annuler);
            case "TERMINEE":
                return UITheme.lien("Reçu", 15, UITheme.TEXTE, () -> JOptionPane.showMessageDialog(this,
                        "Parking Centre · C02\nLun. 2 nov. · 10:00 → 12:00\nMontant payé : 4,00 € (carte •••• 4242)",
                        "Reçu", JOptionPane.INFORMATION_MESSAGE));
            default:
                return UITheme.texte("Paiement refusé", 14.5f, false, UITheme.TEXTE_DOUX);
        }
    }

    private void annuler() {
        int choix = JOptionPane.showConfirmDialog(this, "Annuler cette réservation ? Elle sera remboursée.",
                "Annuler la réservation", JOptionPane.YES_NO_OPTION);
        if (choix == JOptionPane.YES_OPTION) {
            JOptionPane.showMessageDialog(this, "Réservation annulée.", "Annulation", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /** Carte noire avec un bandeau hachuré noir/lime en haut. */
    static class CarteHachuree extends Carte {
        CarteHachuree() {
            super(UITheme.NOIR);
            rayon(40);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = UITheme.lisse(g0);
            g.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 40, 40));
            g.setColor(UITheme.NOIR);
            g.fillRect(0, 0, getWidth(), getHeight());
            UITheme.hachures(g, 0, 0, getWidth(), 16, UITheme.NOIR, UITheme.LIME, 26);
            g.dispose();
        }
    }

    /** Barre de progression arrondie lime sur fond gris foncé. */
    static class Progression extends JComponent {
        private final double valeur;

        Progression(double valeur) {
            this.valeur = valeur;
            setPreferredSize(new Dimension(480, 8));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = UITheme.lisse(g0);
            g.setColor(new Color(0x2E2F2B));
            g.fillRoundRect(0, 0, getWidth(), 8, 8, 8);
            g.setColor(UITheme.LIME);
            g.fillRoundRect(0, 0, (int) Math.max(8, getWidth() * valeur), 8, 8, 8);
            g.dispose();
        }
    }
}
