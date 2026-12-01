package com.parking.ui.gui.views;

import com.fasterxml.jackson.databind.JsonNode;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Administration (maquette p.16) : places à vérifier et utilisateurs.
 * Données : GET /admin/statistiques, GET /admin/places?aValider=true, GET /admin/utilisateurs ;
 * actions : POST /admin/places/{id}/validation, DELETE /admin/utilisateurs/{id}.
 */
public class AdminView extends JPanel implements Router.Rafraichissable {
    private final Consumer<Screen> navigate;
    private final JPanel conteneur = new JPanel(new BorderLayout());

    public AdminView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout());
        conteneur.setOpaque(false);
        add(Page.defilante(conteneur, UITheme.FOND, 30, 48), BorderLayout.CENTER);
    }

    @Override
    public void rafraichir() {
        Pile p = new Pile();
        p.ajouter(UITheme.titrePage("Places", "à vérifier"));
        p.espace(20);
        Utilisateur u = GareoContext.getInstance().getUtilisateur();
        if (u == null || !"ADMIN".equals(u.getRole())) {
            p.ajouter(EtatVide.carte("Accès réservé aux administrateurs",
                    "Connecte-toi avec le compte administrateur (variables ADMIN_EMAIL et ADMIN_MOT_DE_PASSE au démarrage de l'API).",
                    new Bouton("Se connecter", Bouton.Style.NOIR).marges(11, 20).action(() -> {
                        GareoContext.getInstance().deconnecter();
                        GareoContext.getInstance().setInscriptionDemandee(false);
                        navigate.accept(Screen.AUTH);
                    })));
            afficher(p);
            return;
        }
        ApiClient api = GareoContext.getInstance().getApi();
        JsonNode stats;
        JsonNode places;
        JsonNode utilisateurs;
        try {
            stats = api.get("/admin/statistiques");
            places = api.get("/admin/places?aValider=true&taille=100");
            utilisateurs = api.get("/admin/utilisateurs?taille=100");
        } catch (ApiClient.ErreurApi e) {
            p.ajouter(EtatVide.erreur("Impossible de charger l'administration", e.getMessage(),
                    new Bouton("Réessayer", Bouton.Style.NOIR).marges(11, 20).action(this::rafraichir)));
            afficher(p);
            return;
        }

        p.ajouter(UITheme.grille(3, 14,
                chiffre("En attente", stats.path("placesEnAttente").asText("0"), true),
                chiffre("Places validées", stats.path("placesActives").asText("0"), false),
                chiffre("Utilisateurs", stats.path("utilisateurs").asText("0"), false)));
        p.espace(18);
        p.ajouter(tableauPlaces(places.path("elements")));
        p.espace(28);
        p.ajouter(UITheme.titrePage("Utilisateurs", "", 32, UITheme.TEXTE));
        p.espace(14);
        p.ajouter(tableauUtilisateurs(utilisateurs, u.getIdUtilisateur()));
        afficher(p);
    }

    private void afficher(JComponent contenu) {
        conteneur.removeAll();
        conteneur.add(contenu);
        conteneur.revalidate();
        conteneur.repaint();
    }

    // ---------- Places à vérifier ----------

    private JComponent tableauPlaces(JsonNode places) {
        Tableau t = new Tableau(new double[]{0.1, 0.17, 0.23, 0.1, 0.09, 0.11, 0.2}, true,
                "Place", "Parking", "Adresse", "Type", "Tarif", "Soumise le", "Décision");
        for (JsonNode pl : places) {
            JsonNode parking = pl.path("parking");
            t.ajouterLigne(Tableau.cellule(pl.path("numero").asText(), true),
                    Tableau.cellule(parking.path("nom").asText(), false),
                    Tableau.cellule(parking.path("adresse").asText(), false),
                    Tableau.cellule(Formats.typePlace(pl.path("typePlace").asText()), false),
                    Tableau.cellule(Formats.tarif(pl.path("tarifHoraireCentimes").asLong()), false),
                    Tableau.cellule(Formats.date(ApiClient.date(pl.path("misAJourLe"))), false),
                    decision(pl));
        }
        if (places.isEmpty()) {
            t.ajouterMessage("Aucune place en attente de vérification.");
        }
        return t;
    }

    /** Boutons « Valider / Refuser ». */
    private JComponent decision(JsonNode place) {
        int id = place.path("id").asInt();
        Ligne l = new Ligne(8);
        l.ajouter(new Bouton("Valider", Bouton.Style.LIME).marges(11, 16).taille(15).action(() -> decider(id, "VALIDEE")));
        l.ajouter(new Bouton("Refuser", Bouton.Style.CONTOUR).marges(11, 16).taille(15).action(() -> {
            int choix = JOptionPane.showConfirmDialog(this, "Refuser la place « " + place.path("numero").asText() + " » ?",
                    "Refuser la place", JOptionPane.YES_NO_OPTION);
            if (choix == JOptionPane.YES_OPTION) {
                decider(id, "REFUSEE");
            }
        }));
        return l;
    }

    private void decider(int idPlace, String decision) {
        try {
            GareoContext.getInstance().getApi().post("/admin/places/" + idPlace + "/validation", Map.of("decision", decision));
        } catch (ApiClient.ErreurApi e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Administration", JOptionPane.WARNING_MESSAGE);
        }
        rafraichir();
    }

    // ---------- Utilisateurs ----------

    private JComponent tableauUtilisateurs(JsonNode page, int idAdmin) {
        Tableau t = new Tableau(new double[]{0.24, 0.32, 0.16, 0.14, 0.14}, true,
                "Nom", "Email", "Rôle", "Inscrit le", "");
        for (JsonNode u : page.path("elements")) {
            int id = u.path("id").asInt();
            String nom = u.path("prenom").asText() + " " + u.path("nom").asText();
            JComponent action = id == idAdmin ? UITheme.texte("C'est toi", 14.5f, false, UITheme.TEXTE_DOUX)
                    : UITheme.lien("Supprimer", 15, UITheme.ROUGE, () -> supprimer(id, nom, u.path("email").asText()));
            t.ajouterLigne(Tableau.cellule(nom, true), Tableau.cellule(u.path("email").asText(), false),
                    Tableau.cellule(Formats.role(u.path("role").asText()), false),
                    Tableau.cellule(Formats.date(ApiClient.date(u.path("dateInscription"))), false), action);
        }
        long total = page.path("total").asLong();
        if (total > page.path("elements").size()) {
            t.ajouterMessage("… et " + (total - page.path("elements").size()) + " autres utilisateurs");
        }
        return t;
    }

    private void supprimer(int id, String nom, String email) {
        int choix = JOptionPane.showConfirmDialog(this, "Supprimer définitivement " + nom + " (" + email + ") "
                        + "et toutes ses données (véhicules, places, réservations) ?",
                "Supprimer l'utilisateur", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            GareoContext.getInstance().getApi().delete("/admin/utilisateurs/" + id);
        } catch (ApiClient.ErreurApi e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Administration", JOptionPane.WARNING_MESSAGE);
        }
        rafraichir();
    }

    private static JComponent chiffre(String libelle, String valeur, boolean sombre) {
        Pile p = new Pile();
        p.ajouter(UITheme.texte(libelle, 14.5f, false, sombre ? UITheme.TEXTE_SUR_NOIR : UITheme.TEXTE_DOUX));
        p.espace(8);
        JLabel v = new JLabel(valeur);
        v.setFont(UITheme.titre(38, true));
        v.setForeground(sombre ? UITheme.LIME : UITheme.TEXTE);
        p.ajouter(v);
        Carte c = new Carte(sombre ? UITheme.NOIR : UITheme.BLANC).marge(20, 20, 22, 20);
        c.add(p);
        return c;
    }
}
