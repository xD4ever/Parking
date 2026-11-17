package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.function.Consumer;

/** Détail d'une place et réservation (maquette p.6). */
public class PlaceDetailView extends JPanel implements Router.Rafraichissable {
    private static final String[] VEHICULES = {"Renault Zoé · GH-482-KL (électrique)", "Peugeot 208 · AB-123-CD (thermique)"};

    private final Consumer<Screen> navigate;
    private final JLabel compatibilite = new JLabel();
    private final JLabel arrivee = UITheme.texte("", 17, true, UITheme.TEXTE);
    private final JLabel duree = UITheme.texte("", 17, true, UITheme.TEXTE);
    private final JLabel calcul = UITheme.texte("", 15, false, UITheme.TEXTE_DOUX);
    private final JLabel sousTotal = UITheme.texte("", 15, false, UITheme.TEXTE);
    private final JLabel total = new JLabel();
    private final Bouton payer = new Bouton("", Bouton.Style.NOIR).marges(19, 22).taille(18);
    private final Carte barreCompatibilite = new Carte(UITheme.NOIR).rayon(22).marge(14, 22);

    public PlaceDetailView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout());

        JPanel colonnes = new JPanel(new BorderLayout(30, 0));
        colonnes.setOpaque(false);
        colonnes.add(partieGauche(), BorderLayout.CENTER);
        JPanel droite = new JPanel(new BorderLayout());
        droite.setOpaque(false);
        droite.setBorder(new EmptyBorder(30, 0, 0, 0));
        droite.add(reservation(), BorderLayout.NORTH);
        colonnes.add(droite, BorderLayout.EAST);

        Pile page = new Pile();
        page.ajouterNaturel(lienRetour("Retour aux résultats", () -> navigate.accept(Screen.SEARCH)));
        page.espace(6);
        page.ajouter(colonnes);
        add(Page.defilante(page, UITheme.FOND, 22, 48), BorderLayout.CENTER);
        rafraichir();
    }

    /** « ‹ Retour aux résultats » */
    static JComponent lienRetour(String texte, Runnable action) {
        Bouton b = new Bouton(texte, Bouton.Style.TEXTE).icone(Icones.chevronGauche(15, UITheme.TEXTE)).marges(6, 0).taille(15.5f);
        b.action(action);
        return b;
    }

    @Override
    public void rafraichir() {
        GareoContext.Recherche r = GareoContext.getInstance().getRecherche();
        long prix = 250L * r.heures();
        arrivee.setText(Formats.jourHeure(r.debut()));
        duree.setText(r.heures() + " h · fin " + Formats.heure(r.debut().plusHours(r.heures())));
        calcul.setText("2,50 € × " + r.heures() + " h");
        sousTotal.setText(Formats.euros(prix));
        total.setText(Formats.euros(prix));
        payer.setText("Réserver et payer " + Formats.euros(prix));
    }

    // ---------- Colonne de gauche ----------

    private JComponent partieGauche() {
        Pile p = new Pile();
        p.ajouter(UITheme.titreSection("Parking Gare · place B14", 44));
        p.espace(6);
        p.ajouter(UITheme.texte("Place de la Gare, Valenciennes · 350 m de ta destination", 17, false, UITheme.TEXTE_DOUX));
        p.espace(20);
        p.ajouter(new Illustration());
        p.espace(14);
        p.ajouter(UITheme.grille(4, 12, info("Type", "Électrique"), info("Tarif", "2,50 €/h"),
                info("Accès", "Lecture de plaque"), info("Hauteur max", "1,90 m")));
        p.espace(12);
        compatibilite.setFont(UITheme.texte(16, false));
        compatibilite.setForeground(Color.WHITE);
        compatibilite.setIconTextGap(12);
        barreCompatibilite.add(compatibilite);
        majCompatibilite(0);
        p.ajouter(barreCompatibilite);
        p.espace(14);
        Pile acces = new Pile();
        acces.ajouter(UITheme.titreSection("Comment y accéder", 20));
        acces.espace(10);
        acces.ajouter(UITheme.paragraphe("Entrée par la rue de la Gare, la barrière lit ta plaque. Niveau -1, allée B, "
                + "la place B14 est la 3<sup>e</sup> à droite, borne verte. Les informations d'accès complètes "
                + "s'affichent après le paiement.", 16, UITheme.TEXTE, 800));
        Carte c = new Carte(UITheme.BLANC).marge(20, 22);
        c.add(acces);
        p.ajouter(c);
        return p;
    }

    private static JComponent info(String libelle, String valeur) {
        Pile p = new Pile();
        p.ajouter(UITheme.texte(libelle, 13.5f, false, UITheme.TEXTE_DOUX));
        p.espace(4);
        p.ajouter(UITheme.texte(valeur, 18, true, UITheme.TEXTE));
        Carte c = new Carte(UITheme.BLANC).rayon(22).marge(16, 16);
        c.add(p);
        return c;
    }

    /** Message vert/rouge selon la compatibilité du véhicule choisi avec la place électrique. */
    private void majCompatibilite(int vehicule) {
        if (vehicule == 0) {
            barreCompatibilite.setFond(UITheme.NOIR);
            compatibilite.setIcon(Icones.coche(18, UITheme.LIME));
            compatibilite.setText("<html>Compatible avec ta <b>Renault Zoé</b> : recharge disponible.</html>");
        } else {
            barreCompatibilite.setFond(UITheme.ROUGE);
            compatibilite.setIcon(null);
            compatibilite.setText("<html>Ta <b>Peugeot 208</b> est thermique : elle ne peut pas occuper une place électrique.</html>");
        }
        payer.setEnabled(vehicule == 0);
    }

    // ---------- Colonne de droite : réservation ----------

    private JComponent reservation() {
        Pile p = new Pile();
        p.ajouter(UITheme.titreSection("Réserver cette place", 26));
        p.espace(16);
        p.ajouter(UITheme.grille(2, 12, boiteInfo("Arrivée", arrivee), boiteInfo("Durée", duree)));
        p.espace(20);
        JComboBox<String> vehicule = Champ.liste(UITheme.CHAMP, VEHICULES);
        vehicule.setPreferredSize(new Dimension(100, 56));
        vehicule.addActionListener(e -> majCompatibilite(vehicule.getSelectedIndex()));
        p.ajouter(UITheme.champ("Véhicule", true, vehicule));
        p.espace(16);
        JSeparator sep = new JSeparator();
        sep.setForeground(UITheme.LIGNE);
        p.ajouter(sep);
        p.espace(12);
        p.ajouter(new Ligne(8).ajouter(calcul).pousser().ajouter(sousTotal));
        p.espace(6);
        total.setFont(UITheme.titre(36, true));
        p.ajouter(new Ligne(8).ajouter(UITheme.texte("Total", 16, true, UITheme.TEXTE)).pousser().ajouter(total));
        p.espace(14);
        p.ajouter(UITheme.libelle("Moyen de paiement", false));
        p.espace(8);
        p.ajouter(moyenPaiement());
        p.espace(14);
        p.ajouter(optionPlaceExacte());
        p.espace(16);
        payer.action(this::reserver);
        p.ajouter(payer);
        p.espace(14);
        JLabel cadenas = new JLabel(Icones.cadenas(17, UITheme.TEXTE));
        cadenas.setVerticalAlignment(SwingConstants.TOP);
        Ligne note = new Ligne(10);
        note.ajouter(cadenas);
        note.ajouter(UITheme.paragraphe("La place est bloquée pour toi pendant le paiement (réservation « en attente »). "
                + "Si le paiement est refusé, elle est annulée et la place se libère.", 13.5f, UITheme.TEXTE_DOUX, 360));
        p.ajouter(note);

        Carte c = new Carte(UITheme.BLANC).marge(26, 24);
        c.add(p);
        c.largeur(470);
        return c;
    }

    private static JComponent boiteInfo(String libelle, JLabel valeur) {
        Pile p = new Pile();
        p.ajouter(UITheme.texte(libelle, 13.5f, false, UITheme.TEXTE_DOUX));
        p.espace(3);
        p.ajouter(valeur);
        Carte c = new Carte(UITheme.CHAMP).rayon(18).marge(12, 14);
        c.add(p);
        return c;
    }

    private JComponent moyenPaiement() {
        JComponent carteBancaire = new JComponent() {
            {
                setPreferredSize(new Dimension(44, 30));
            }

            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = UITheme.lisse(g0);
                g.setColor(UITheme.NOIR);
                g.fillRoundRect(0, 0, 44, 30, 8, 8);
                g.dispose();
            }
        };
        Ligne l = new Ligne(14);
        l.ajouter(carteBancaire);
        l.ajouter(UITheme.texte("Carte •••• 4242", 16, true, UITheme.TEXTE));
        l.pousser();
        l.ajouter(UITheme.lien("Changer", 14, UITheme.TEXTE_DOUX, () -> JOptionPane.showMessageDialog(this,
                "Le changement de carte arrive bientôt.", "Moyen de paiement", JOptionPane.INFORMATION_MESSAGE)));
        Carte c = new Carte(UITheme.BLANC).rayon(18).bord(UITheme.NOIR, 1.5f).marge(12, 16);
        c.add(l);
        return c;
    }

    /** Option future « Choisir ma place exacte » (maquette p.17). */
    private JComponent optionPlaceExacte() {
        Ligne l = new Ligne(10);
        l.ajouterEtire(UITheme.paragraphe("<b>Choisir ma place exacte (étage, ascenseur) · +1,00 €</b>", 15, UITheme.TEXTE, 300));
        l.ajouter(new Etiquette("Bientôt", Etiquette.Style.NOIR_LIME));
        Carte c = new Carte(null).rayon(18).pointille(UITheme.NOIR).marge(12, 16);
        c.add(l);
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                navigate.accept(Screen.FUTURE);
            }
        });
        return c;
    }

    private void reserver() {
        if (GareoContext.getInstance().getUtilisateur() == null) {
            JOptionPane.showMessageDialog(this, "Le compte n'est demandé qu'au moment de réserver : connecte-toi ou crée ton compte.",
                    "Réserver", JOptionPane.INFORMATION_MESSAGE);
            GareoContext.getInstance().setInscriptionDemandee(false);
            navigate.accept(Screen.AUTH);
            return;
        }
        JOptionPane.showMessageDialog(this, "Paiement accepté : ta réservation est confirmée.", "Réservation", JOptionPane.INFORMATION_MESSAGE);
        navigate.accept(Screen.RESERVATIONS);
    }

    /** Dessin de la place vue du dessus : bandeau hachuré, marquages, voiture, borne. */
    private static class Illustration extends JComponent {
        Illustration() {
            setPreferredSize(new Dimension(400, 270));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = UITheme.lisse(g0);
            int w = getWidth();
            int h = getHeight();
            g.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, 34, 34));
            g.setColor(UITheme.GRIS_BARRE);
            g.fillRect(0, 0, w, h);
            UITheme.hachures(g, 0, 0, w, 16, UITheme.NOIR, UITheme.LIME, 26);
            g.setColor(Color.WHITE);
            int gauche = (int) (w * 0.38);
            int droite = (int) (w * 0.63);
            g.fillRect(gauche, 46, 4, h - 72);
            g.fillRect(droite, 46, 4, h - 72);
            // voiture
            int cx = (gauche + droite) / 2;
            int vw = 66;
            int vh = 146;
            int vy = (h - vh) / 2 + 8;
            g.setColor(UITheme.NOIR);
            g.fillRoundRect(cx - vw / 2 - 4, vy + 26, 8, 22, 4, 4);
            g.fillRoundRect(cx + vw / 2 - 4, vy + 26, 8, 22, 4, 4);
            g.fillRoundRect(cx - vw / 2 - 4, vy + vh - 50, 8, 22, 4, 4);
            g.fillRoundRect(cx + vw / 2 - 4, vy + vh - 50, 8, 22, 4, 4);
            g.fillRoundRect(cx - vw / 2, vy, vw, vh, 40, 40);
            g.setColor(new Color(0x6B6C67));
            g.fillRoundRect(cx - 22, vy + 26, 44, 26, 12, 12);
            g.fillRoundRect(cx - 22, vy + vh - 44, 44, 18, 10, 10);
            // borne de recharge
            int bx = droite + 44;
            g.setColor(UITheme.NOIR);
            g.fillOval(bx, 60, 58, 58);
            Icones.eclair(26, UITheme.LIME).paintIcon(this, g, bx + 16, 76);
            g.dispose();
        }
    }
}
