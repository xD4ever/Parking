package com.parking.ui.gui.views;

import com.fasterxml.jackson.databind.JsonNode;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Profil et véhicules (maquette p.4).
 * Connecté : identité et véhicules viennent de l'API (GET/POST /moi/vehicules).
 * Sans compte : données de démonstration des maquettes.
 */
public class VehiculesView extends JPanel implements Router.Rafraichissable {
    private static final String[] TYPES = {"NORMALE", "THERMIQUE", "ELECTRIQUE", "CAMION"};

    /** Un véhicule affiché : immatriculation, marque, modèle, type. */
    private record Vehicule(String immatriculation, String marque, String modele, String type) {
    }

    private final Consumer<Screen> navigate;
    private final JPanel conteneur = new JPanel(new BorderLayout());
    private String erreurChargement;

    public VehiculesView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout());
        conteneur.setOpaque(false);
        add(Page.defilante(conteneur, UITheme.FOND, 30, 48), BorderLayout.CENTER);
        rafraichir();
    }

    @Override
    public void rafraichir() {
        List<Vehicule> vehicules = chargerVehicules();
        conteneur.removeAll();
        JPanel corps = new JPanel(new BorderLayout(28, 0));
        corps.setOpaque(false);
        JPanel menu = new JPanel(new BorderLayout());
        menu.setOpaque(false);
        menu.add(new MenuCompte(navigate, Screen.PROFILE), BorderLayout.NORTH);
        corps.add(menu, BorderLayout.WEST);
        corps.add(contenu(vehicules), BorderLayout.CENTER);
        conteneur.add(corps);
        conteneur.revalidate();
        conteneur.repaint();
    }

    private JComponent contenu(List<Vehicule> vehicules) {
        Pile p = new Pile();
        p.ajouter(UITheme.titrePage("Profil", "et véhicules"));
        p.espace(20);
        p.ajouter(identite());
        p.espace(18);
        JPanel liste = UITheme.grille(2, 14);
        // véhicule par défaut : celui choisi précédemment, sinon le premier
        String parDefaut = GareoContext.getInstance().getVehiculeParDefaut();
        if (vehicules.stream().noneMatch(v -> v.immatriculation().equals(parDefaut))) {
            GareoContext.getInstance().setVehiculeParDefaut(vehicules.isEmpty() ? null : vehicules.get(0).immatriculation());
        }
        for (Vehicule v : vehicules) {
            liste.add(carteVehicule(v));
        }
        if (vehicules.isEmpty()) {
            Carte vide = new Carte(UITheme.BLANC).marge(26, 24);
            String message = erreurChargement != null ? "Impossible de charger tes véhicules : " + erreurChargement
                    : "Aucun véhicule enregistré pour l'instant.";
            vide.add(UITheme.paragraphe(message, 15, erreurChargement != null ? UITheme.ROUGE : UITheme.TEXTE_DOUX, 380));
            liste.add(vide);
        }
        p.ajouter(liste);
        p.espace(18);
        p.ajouter(formulaireAjout());
        return p;
    }

    /** Nom, email, téléphone, date d'inscription. */
    private JComponent identite() {
        Utilisateur u = GareoContext.getInstance().getUtilisateur();
        String email = u == null ? "malek@exemple.fr" : u.getEmail();
        String tel = u == null ? "06 12 34 56 78" : (u.getTelephone() == null || u.getTelephone().isBlank() ? "—" : u.getTelephone());
        String depuis = u == null || u.getDateInscription() == null ? "octobre 2026" : Formats.moisAnnee(u.getDateInscription());
        JPanel grille = UITheme.grille(4, 12,
                info("Nom", GareoContext.getInstance().nomAffiche()), info("Email", email),
                info("Téléphone", tel), info("Inscrit depuis", depuis));
        Carte c = new Carte(UITheme.BLANC).marge(22, 22);
        c.add(grille);
        return c;
    }

    private static JComponent info(String libelle, String valeur) {
        Pile p = new Pile();
        p.ajouter(UITheme.texte(libelle, 13.5f, false, UITheme.TEXTE_DOUX));
        p.espace(5);
        p.ajouter(UITheme.texte(valeur, 17.5f, true, UITheme.TEXTE));
        return p;
    }

    /** Carte d'un véhicule : noire pour le véhicule par défaut, blanche sinon. */
    private JComponent carteVehicule(Vehicule v) {
        boolean parDefaut = v.immatriculation().equals(GareoContext.getInstance().getVehiculeParDefaut());
        Color texte = parDefaut ? Color.WHITE : UITheme.TEXTE;
        Ligne l = new Ligne(16);
        l.ajouter(UITheme.pastille(Icones.voiture(30, parDefaut ? UITheme.NOIR : new Color(0x5E5F5A)), 64,
                parDefaut ? UITheme.LIME : UITheme.GRIS_TAG, 18));
        Pile noms = new Pile();
        noms.ajouter(UITheme.texte(v.marque() + " " + v.modele(), 19, true, texte));
        noms.espace(3);
        noms.ajouter(UITheme.texte(v.immatriculation() + (parDefaut ? " · par défaut" : ""), 14.5f, false,
                parDefaut ? UITheme.TEXTE_SUR_NOIR : UITheme.TEXTE_DOUX));
        l.ajouterEtire(noms);
        Pile droite = new Pile();
        droite.ajouterDroite(new Etiquette(libelleType(v.type()), parDefaut ? Etiquette.Style.LIME : Etiquette.Style.GRIS));
        if (GareoContext.getInstance().estConnecte()) {
            droite.espace(8);
            droite.ajouterDroite(UITheme.lien("Retirer", 13.5f, parDefaut ? UITheme.TEXTE_SUR_NOIR : UITheme.TEXTE_DOUX,
                    () -> supprimer(v)));
        }
        l.ajouter(droite);
        Carte c = new Carte(parDefaut ? UITheme.NOIR : UITheme.BLANC).marge(18, 20);
        c.add(l);
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.setToolTipText("Choisir comme véhicule par défaut");
        c.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                GareoContext.getInstance().setVehiculeParDefaut(v.immatriculation());
                rafraichir();
            }
        });
        return c;
    }

    /** DELETE /moi/vehicules/{immatriculation} (refusé si le véhicule a une réservation en cours ou à venir). */
    private void supprimer(Vehicule v) {
        int choix = JOptionPane.showConfirmDialog(this, "Retirer la " + v.marque() + " " + v.modele() + " (" + v.immatriculation() + ") ?",
                "Retirer un véhicule", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            GareoContext.getInstance().getApi().delete("/moi/vehicules/" + ApiClient.enc(v.immatriculation()));
        } catch (ApiClient.ErreurApi e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Retirer un véhicule", JOptionPane.WARNING_MESSAGE);
        }
        rafraichir();
    }

    /** Formulaire « Ajouter un véhicule ». */
    private JComponent formulaireAjout() {
        Champ.Texte immat = Champ.texte("FR-901-TX", UITheme.CHAMP)
                .obligatoire("Saisis l'immatriculation")
                .regle(Champ.IMMATRICULATION, "Immatriculation invalide (ex : AB-123-CD)");
        Champ.Texte marque = Champ.texte("Renault", UITheme.CHAMP).obligatoire("Saisis la marque");
        Champ.Texte modele = Champ.texte("Master", UITheme.CHAMP).obligatoire("Saisis le modèle");
        for (Champ.Texte c : new Champ.Texte[]{immat, marque, modele}) {
            c.setPreferredSize(new Dimension(100, 56));
        }
        Selecteur type = new Selecteur(Bouton.Style.LIME, Bouton.Style.GRIS);
        Ligne choix = new Ligne(10);
        for (String t : TYPES) {
            choix.ajouter(type.ajouter(libelleType(t)).marges(13, 20).taille(15.5f));
        }

        Pile p = new Pile();
        Ligne entete = new Ligne(10);
        entete.ajouter(UITheme.titreSection("Ajouter un véhicule", 21));
        entete.pousser();
        entete.ajouter(UITheme.mentionObligatoire("Champ obligatoire"));
        p.ajouter(entete);
        p.espace(18);
        p.ajouter(UITheme.grille(4, 16, UITheme.champ("Immatriculation", true, immat),
                UITheme.champ("Marque", true, marque), UITheme.champ("Modèle", true, modele), new JLabel()));
        p.espace(18);
        p.ajouter(UITheme.libelle("Type de véhicule", true));
        p.espace(10);
        p.ajouter(choix);
        p.espace(14);
        p.ajouter(UITheme.paragraphe("Compatibilité : normale ou thermique → places standard ; électrique → standard ou électrique ; "
                + "camion → places camion uniquement.", 15, UITheme.TEXTE_DOUX, 900));
        p.espace(14);
        Bouton enregistrer = new Bouton("Enregistrer le véhicule", Bouton.Style.NOIR).marges(16, 26).taille(16.5f);
        enregistrer.action(() -> {
            if (Champ.verifierTous(immat, marque, modele)) {
                enregistrer(immat.getText(), marque.getText(), modele.getText(), TYPES[type.getChoix()]);
            }
        });
        p.ajouterDroite(enregistrer);

        Carte c = new Carte(UITheme.BLANC).marge(24, 22);
        c.add(p);
        return c;
    }

    // ---------- Données ----------

    /** Véhicules de l'utilisateur connecté (API), sinon ceux de la maquette. */
    private List<Vehicule> chargerVehicules() {
        erreurChargement = null;
        List<Vehicule> liste = new ArrayList<>();
        if (GareoContext.getInstance().getUtilisateur() == null) {
            liste.add(new Vehicule("GH-482-KL", "Renault", "Zoé", "ELECTRIQUE"));
            liste.add(new Vehicule("AB-123-CD", "Peugeot", "208", "THERMIQUE"));
            return liste;
        }
        try {
            for (JsonNode v : GareoContext.getInstance().getApi().get("/moi/vehicules")) {
                liste.add(new Vehicule(v.get("immatriculation").asText(), v.get("marque").asText(),
                        v.get("modele").asText(), v.get("typeVehicule").asText()));
            }
        } catch (ApiClient.ErreurApi e) {
            erreurChargement = e.getMessage();
        }
        return liste;
    }

    private void enregistrer(String immat, String marque, String modele, String type) {
        if (GareoContext.getInstance().getUtilisateur() == null) {
            JOptionPane.showMessageDialog(this, "Connecte-toi pour enregistrer tes véhicules.", "Ajouter un véhicule", JOptionPane.INFORMATION_MESSAGE);
            GareoContext.getInstance().setInscriptionDemandee(false);
            navigate.accept(Screen.AUTH);
            return;
        }
        try {
            GareoContext.getInstance().getApi().post("/moi/vehicules", Map.of(
                    "immatriculation", immat.trim(), "marque", marque.trim(), "modele", modele.trim(), "typeVehicule", type));
            rafraichir();
        } catch (ApiClient.ErreurApi e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Ajouter un véhicule", JOptionPane.WARNING_MESSAGE);
        }
    }

    static String libelleType(String type) {
        switch (type == null ? "" : type) {
            case "NORMALE":
                return "Normale";
            case "ELECTRIQUE":
                return "Électrique";
            case "CAMION":
                return "Camion";
            default:
                return "Thermique";
        }
    }
}
