package com.parking.ui.gui.views;

import com.fasterxml.jackson.databind.JsonNode;
import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Détail d'une place et réservation (maquette p.6).
 * Invité : il choisit seulement un type de véhicule ; le paiement se fait après connexion (retour ici ensuite).
 * Connecté : il choisit un de ses véhicules (chargés depuis l'API) et paie.
 */
public class PlaceDetailView extends JPanel implements Router.Rafraichissable {
    /** La place affichée est une place électrique à 2,50 €/h (données de démonstration de la maquette). */
    private static final long TARIF_CENTIMES = 250;
    private static final String[] TYPES = {"Voiture électrique", "Voiture thermique", "Camion"};
    private static final String[] CODES_TYPES = {"ELECTRIQUE", "THERMIQUE", "CAMION"};

    /** Un véhicule proposé dans la liste : texte affiché, type, nom court. */
    private record Vehicule(String libelle, String type, String nom) {
    }

    private final Consumer<Screen> navigate;
    private final JLabel compatibilite = new JLabel();
    private final Carte barreCompatibilite = new Carte(UITheme.NOIR).rayon(22).marge(14, 22);
    private final JPanel colonneDroite = new JPanel(new BorderLayout());
    private Bouton boutonReserver;

    public PlaceDetailView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout());

        JPanel colonnes = new JPanel(new BorderLayout(30, 0));
        colonnes.setOpaque(false);
        colonnes.add(partieGauche(), BorderLayout.CENTER);
        colonneDroite.setOpaque(false);
        colonnes.add(colonneDroite, BorderLayout.EAST);

        // le lien « ‹ page précédente » est ajouté au-dessus par la fenêtre (GareoMainFrame)
        add(Page.defilante(colonnes, UITheme.FOND, 22, 48), BorderLayout.CENTER);
        rafraichir();
    }

    /** Reconstruit le panneau de réservation selon que l'on est connecté ou non. */
    @Override
    public void rafraichir() {
        colonneDroite.removeAll();
        colonneDroite.add(reservation(), BorderLayout.NORTH);
        colonneDroite.revalidate();
        colonneDroite.repaint();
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

    /**
     * Message de compatibilité avec la place électrique (règle Vehicule.estCompatible du backend).
     * nom = nom du véhicule de l'utilisateur, ou null pour un invité.
     */
    private void majCompatibilite(String type, String nom) {
        boolean compatible = "ELECTRIQUE".equals(type);
        if (compatible) {
            barreCompatibilite.setFond(UITheme.NOIR);
            compatibilite.setIcon(Icones.coche(18, UITheme.LIME));
            compatibilite.setText(nom == null
                    ? "<html>Compatible avec une <b>voiture électrique</b> : recharge disponible.</html>"
                    : "<html>Compatible avec ta <b>" + nom + "</b> : recharge disponible.</html>");
        } else {
            barreCompatibilite.setFond(UITheme.ROUGE);
            compatibilite.setIcon(null);
            String sujet = nom == null ? ("CAMION".equals(type) ? "Un camion" : "Une voiture thermique")
                    : "Ta " + nom + " (" + ("CAMION".equals(type) ? "camion" : "thermique") + ")";
            compatibilite.setText("<html><b>" + sujet + "</b> ne peut pas occuper cette place électrique.</html>");
        }
        if (boutonReserver != null) {
            boutonReserver.setEnabled(compatible);
        }
    }

    // ---------- Colonne de droite : réservation ----------

    private JComponent reservation() {
        GareoContext.Recherche r = GareoContext.getInstance().getRecherche();
        boolean invite = GareoContext.getInstance().estInvite();
        long prix = TARIF_CENTIMES * r.heures();

        Pile p = new Pile();
        p.ajouter(UITheme.titreSection("Réserver cette place", 26));
        p.espace(16);
        p.ajouter(UITheme.grille(2, 12,
                boiteInfo("Arrivée", Formats.jourHeure(r.debut())),
                boiteInfo("Durée", r.heures() + " h · fin " + Formats.heure(r.debut().plusHours(r.heures())))));
        p.espace(20);

        boutonReserver = invite
                ? new Bouton("Se connecter pour réserver · " + Formats.euros(prix), Bouton.Style.NOIR)
                : new Bouton("Réserver et payer " + Formats.euros(prix), Bouton.Style.NOIR);
        boutonReserver.marges(19, 22).taille(18);

        // véhicule : un type pour l'invité, ses véhicules pour l'utilisateur connecté
        if (invite) {
            JComboBox<String> type = Champ.liste(UITheme.CHAMP, TYPES);
            type.setPreferredSize(new Dimension(100, 56));
            int choix = java.util.Arrays.asList(CODES_TYPES).indexOf(r.typeVehicule());
            type.setSelectedIndex(Math.max(0, choix));
            type.addActionListener(e -> majCompatibilite(CODES_TYPES[type.getSelectedIndex()], null));
            p.ajouter(UITheme.champ("Type de véhicule", true, type));
            majCompatibilite(CODES_TYPES[type.getSelectedIndex()], null);
        } else {
            List<Vehicule> vehicules = mesVehicules();
            if (vehicules.isEmpty()) {
                p.ajouter(UITheme.libelle("Véhicule", true));
                p.espace(8);
                Carte vide = new Carte(UITheme.CHAMP).rayon(16).marge(14, 16);
                Ligne l = new Ligne(8);
                l.ajouterEtire(UITheme.texte("Aucun véhicule enregistré.", 15, false, UITheme.TEXTE_DOUX));
                l.ajouter(UITheme.lien("Ajouter un véhicule", 15, UITheme.TEXTE, () -> navigate.accept(Screen.PROFILE)));
                vide.add(l);
                p.ajouter(vide);
                majCompatibilite("ELECTRIQUE", null);
                boutonReserver.setEnabled(false);
            } else {
                JComboBox<String> liste = Champ.liste(UITheme.CHAMP, vehicules.stream().map(Vehicule::libelle).toArray(String[]::new));
                liste.setPreferredSize(new Dimension(100, 56));
                liste.addActionListener(e -> {
                    Vehicule v = vehicules.get(liste.getSelectedIndex());
                    majCompatibilite(v.type(), v.nom());
                });
                p.ajouter(UITheme.champ("Véhicule", true, liste));
                majCompatibilite(vehicules.get(0).type(), vehicules.get(0).nom());
            }
        }

        p.espace(16);
        JSeparator sep = new JSeparator();
        sep.setForeground(UITheme.LIGNE);
        p.ajouter(sep);
        p.espace(12);
        p.ajouter(new Ligne(8).ajouter(UITheme.texte("2,50 € × " + r.heures() + " h", 15, false, UITheme.TEXTE_DOUX))
                .pousser().ajouter(UITheme.texte(Formats.euros(prix), 15, false, UITheme.TEXTE)));
        p.espace(6);
        JLabel total = new JLabel(Formats.euros(prix));
        total.setFont(UITheme.titre(36, true));
        p.ajouter(new Ligne(8).ajouter(UITheme.texte("Total", 16, true, UITheme.TEXTE)).pousser().ajouter(total));
        p.espace(14);

        if (invite) {
            p.ajouter(paiementApresConnexion());
        } else {
            p.ajouter(UITheme.libelle("Moyen de paiement", false));
            p.espace(8);
            p.ajouter(moyenPaiement());
        }
        p.espace(14);
        p.ajouter(optionPlaceExacte());
        p.espace(16);
        boutonReserver.action(invite ? () -> connexion(false) : this::reserver);
        p.ajouter(boutonReserver);
        p.espace(12);
        if (invite) {
            Ligne inscription = new Ligne(6);
            inscription.ajouter(UITheme.texte("Pas encore de compte ?", 14.5f, false, UITheme.TEXTE_DOUX));
            inscription.ajouter(UITheme.lien("Créer un compte", 14.5f, UITheme.TEXTE, () -> connexion(true)));
            p.ajouterCentre(inscription);
            p.espace(12);
        }
        JLabel cadenas = new JLabel(Icones.cadenas(17, UITheme.TEXTE));
        cadenas.setVerticalAlignment(SwingConstants.TOP);
        Ligne note = new Ligne(10);
        note.ajouter(cadenas);
        note.ajouterEtire(UITheme.paragraphe("La place est bloquée pour toi pendant le paiement (réservation « en attente »). "
                + "Si le paiement est refusé, elle est annulée et la place se libère.", 13.5f, UITheme.TEXTE_DOUX, 360));
        p.ajouter(note);

        Carte c = new Carte(UITheme.BLANC).marge(26, 24);
        c.add(p);
        c.largeur(470);
        return c;
    }

    /** Invité : on lui explique qu'il paiera après s'être connecté, sans perdre sa recherche. */
    private JComponent paiementApresConnexion() {
        Pile textes = new Pile();
        textes.ajouter(UITheme.texte("Paiement après connexion", 15.5f, true, UITheme.TEXTE));
        textes.espace(3);
        textes.ajouter(UITheme.paragraphe("Tu choisiras ton véhicule et ta carte une fois connecté. "
                + "Ta recherche est gardée, tu reviens directement ici.", 14, UITheme.TEXTE_DOUX, 330));
        JLabel icone = new JLabel(Icones.carteBancaire(22, UITheme.TEXTE));
        icone.setVerticalAlignment(SwingConstants.TOP);
        Ligne l = new Ligne(12);
        l.ajouter(icone);
        l.ajouterEtire(textes);
        Carte c = new Carte(UITheme.CHAMP).rayon(18).marge(14, 16);
        c.add(l);
        return c;
    }

    /** Ouvre la connexion (ou l'inscription) en revenant ensuite sur cette place. */
    private void connexion(boolean inscription) {
        GareoContext.getInstance().setEcranApresConnexion(Screen.DETAIL);
        GareoContext.getInstance().setInscriptionDemandee(inscription);
        navigate.accept(Screen.AUTH);
    }

    /** Véhicules de l'utilisateur connecté (API) ; ceux de la démo si le serveur ne répond pas. */
    private List<Vehicule> mesVehicules() {
        List<Vehicule> liste = new ArrayList<>();
        try {
            for (JsonNode v : GareoContext.getInstance().getApi().get("/moi/vehicules")) {
                String nom = v.get("marque").asText() + " " + v.get("modele").asText();
                String type = v.get("typeVehicule").asText();
                liste.add(new Vehicule(nom + " · " + v.get("immatriculation").asText()
                        + " (" + VehiculesView.libelleType(type).toLowerCase() + ")", type, nom));
            }
        } catch (ApiClient.ErreurApi e) {
            liste.add(new Vehicule("Renault Zoé · GH-482-KL (électrique)", "ELECTRIQUE", "Renault Zoé"));
            liste.add(new Vehicule("Peugeot 208 · AB-123-CD (thermique)", "THERMIQUE", "Peugeot 208"));
        }
        return liste;
    }

    private static JComponent boiteInfo(String libelle, String valeur) {
        Pile p = new Pile();
        p.ajouter(UITheme.texte(libelle, 13.5f, false, UITheme.TEXTE_DOUX));
        p.espace(3);
        p.ajouter(UITheme.texte(valeur, 17, true, UITheme.TEXTE));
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
