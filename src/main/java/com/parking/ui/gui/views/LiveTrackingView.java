package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/**
 * Suivi en direct d'un dépassement (maquette p.8).
 * Hors périmètre du TP côté serveur : l'écran simule le minuteur et la pénalité (2,50 € × 1,5 / h, à la seconde).
 */
public class LiveTrackingView extends JPanel {
    private static final double TARIF_MAJORE_PAR_SECONDE = 2.50 * 1.5 / 3600;

    private int secondes = 10 * 60 + 32; // 10:32 comme sur la maquette
    private final JLabel minuteur = new JLabel();
    private final JLabel penalite = new JLabel();

    public LiveTrackingView(Consumer<Screen> navigate) {
        setLayout(new BorderLayout());

        JPanel colonnes = new JPanel(new BorderLayout(24, 0));
        colonnes.setOpaque(false);
        colonnes.add(partieGauche(navigate), BorderLayout.CENTER);
        JPanel droite = new JPanel(new BorderLayout());
        droite.setOpaque(false);
        droite.add(notifications(), BorderLayout.NORTH);
        colonnes.add(droite, BorderLayout.EAST);

        Pile p = new Pile();
        p.ajouterNaturel(PlaceDetailView.lienRetour("Mes réservations", () -> navigate.accept(Screen.RESERVATIONS)));
        p.espace(8);
        JLabel titre = new JLabel("<html><nobr>Suivi <b>en direct</b> " + UITheme.point("·") + " Parking Gare B14</nobr></html>");
        titre.setFont(UITheme.titre(46, false));
        p.ajouter(titre);
        p.espace(22);
        p.ajouter(colonnes);
        add(Page.defilante(p, UITheme.FOND, 26, 48), BorderLayout.CENTER);

        majAffichage();
        new Timer(1000, e -> {
            secondes++;
            majAffichage();
        }).start();
    }

    private void majAffichage() {
        minuteur.setText(String.format("%d:%02d", secondes / 60, secondes % 60));
        penalite.setText(String.format(java.util.Locale.FRANCE, "+ %.2f €", secondes * TARIF_MAJORE_PAR_SECONDE));
    }

    private JComponent partieGauche(Consumer<Screen> navigate) {
        // Carte du dépassement
        Pile gauche = new Pile();
        gauche.ajouter(UITheme.surTitre("Dépassement en cours", UITheme.SAUMON));
        gauche.espace(8);
        minuteur.setFont(UITheme.titre(90, false));
        minuteur.setForeground(Color.WHITE);
        gauche.ajouter(minuteur);
        gauche.espace(6);
        gauche.ajouter(UITheme.paragraphe("Créneau terminé à 17:00 · tarif majoré 2,50 € × 1,5 / h, compté à la seconde",
                15, UITheme.TEXTE_SUR_NOIR, 470));
        Pile droite = new Pile();
        droite.espace(30);
        droite.ajouterDroite(UITheme.texte("Pénalité actuelle", 15, false, UITheme.TEXTE_SUR_NOIR));
        penalite.setFont(UITheme.titre(52, true));
        penalite.setForeground(UITheme.SAUMON);
        droite.ajouterDroite(penalite);
        Ligne contenu = new Ligne(20);
        contenu.ajouterEtire(gauche);
        contenu.ajouter(droite);
        Carte alerte = new Carte(UITheme.NOIR).rayon(34).bord(UITheme.SAUMON, 2.5f).marge(30, 32);
        alerte.add(contenu);

        // Conseil + actions
        Carte conseil = new Carte(UITheme.BLANC).rayon(22).marge(16, 20);
        conseil.add(UITheme.texte("<html>Le prochain conducteur arrive à <b>17:15</b>. "
                + "Prolonger coûte moins cher que le dépassement.</html>", 16, false, UITheme.TEXTE));
        Ligne actions = new Ligne(12);
        actions.ajouter(new Bouton("Prolonger de 30 min · 1,25 €", Bouton.Style.LIME).marges(19, 28).taille(17)
                .action(() -> JOptionPane.showMessageDialog(this, "Créneau prolongé jusqu'à 17:30.", "Prolonger", JOptionPane.INFORMATION_MESSAGE)));
        actions.ajouter(new Bouton("J'ai libéré la place", Bouton.Style.CONTOUR).marges(19, 28).taille(17)
                .action(() -> navigate.accept(Screen.RESERVATIONS)));

        Pile p = new Pile();
        p.ajouter(alerte);
        p.espace(16);
        p.ajouter(conseil);
        p.espace(16);
        p.ajouter(actions);
        return p;
    }

    private JComponent notifications() {
        Pile p = new Pile();
        Ligne titre = new Ligne(10);
        titre.ajouter(new JLabel(Icones.cloche(18, UITheme.LIME)));
        titre.ajouter(UITheme.surTitre("Notifications", new Color(0xC9CAC4)));
        p.ajouter(titre);
        p.espace(14);
        p.ajouter(notification("17:00 · Ton créneau est terminé", "Chaque seconde de plus est facturée."));
        p.espace(10);
        p.ajouter(notification("16:50 · Plus que 10 minutes", "Pense à prolonger si besoin."));
        p.espace(16);
        p.ajouter(UITheme.paragraphe("Envoyées par le serveur (notifications push) : pas de connexion permanente, "
                + "la batterie est préservée. Sortie détectée par lecture de plaque, scan du QR ou bouton.",
                13.5f, UITheme.TEXTE_SUR_NOIR, 330));
        Carte c = new Carte(UITheme.NOIR).rayon(34).marge(24, 22);
        c.add(p);
        c.largeur(400);
        return c;
    }

    private static JComponent notification(String titre, String texte) {
        Pile p = new Pile();
        p.ajouter(UITheme.texte(titre, 15.5f, true, Color.WHITE));
        p.espace(4);
        p.ajouter(UITheme.texte(texte, 15, false, new Color(0xD8D9D3)));
        Carte c = new Carte(UITheme.SOMBRE_CARTE_2).rayon(20).marge(14, 16);
        c.add(p);
        return c;
    }
}
