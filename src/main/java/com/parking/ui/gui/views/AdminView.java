package com.parking.ui.gui.views;

import com.fasterxml.jackson.databind.JsonNode;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;
import com.parking.util.Conversion;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Administration (maquette p.16), un écran par onglet de l'en-tête :
 * - places à vérifier : GET /admin/statistiques, GET /admin/places?aValider=true, POST /admin/places/{id}/validation ;
 * - utilisateurs : GET /admin/utilisateurs, DELETE /admin/utilisateurs/{id} ;
 * - réservations : GET /admin/reservations?statut=, POST /admin/reservations/{id}/annulation.
 */
public class AdminView extends JPanel implements Router.Rafraichissable {
    /** Onglet affiché par cette vue. */
    public enum Section { PLACES, UTILISATEURS, RESERVATIONS }

    /** Filtres de l'onglet Réservations : libellé et statut envoyé à l'API (null = tous). */
    private static final String[][] FILTRES = {
            {"Toutes", null}, {"En attente", "EN_ATTENTE"}, {"Confirmées", "CONFIRMEE"},
            {"Terminées", "TERMINEE"}, {"Annulées", "ANNULEE"}};

    private final Consumer<Screen> navigate;
    private final Section section;
    private final JPanel conteneur = new JPanel(new BorderLayout());
    private final JPanel zoneReservations = new JPanel(new BorderLayout());
    private int filtre = 0;

    public AdminView(Consumer<Screen> navigate, Section section) {
        this.navigate = navigate;
        this.section = section;
        setLayout(new BorderLayout());
        conteneur.setOpaque(false);
        zoneReservations.setOpaque(false);
        add(Page.defilante(conteneur, UITheme.FOND, 30, 48), BorderLayout.CENTER);
    }

    @Override
    public void rafraichir() {
        Pile p = new Pile();
        p.ajouter(titre());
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
        try {
            switch (section) {
                case UTILISATEURS:
                    p.ajouter(tableauUtilisateurs(api.get("/admin/utilisateurs?taille=100"), u.getIdUtilisateur()));
                    break;
                case RESERVATIONS:
                    p.ajouter(filtresReservations());
                    p.espace(16);
                    p.ajouter(zoneReservations);
                    chargerReservations();
                    break;
                default:
                    JsonNode stats = api.get("/admin/statistiques");
                    JsonNode places = api.get("/admin/places?aValider=true&taille=100");
                    p.ajouter(UITheme.grille(3, 14,
                            chiffre("En attente", stats.path("placesEnAttente").asText("0"), true),
                            chiffre("Places validées", stats.path("placesActives").asText("0"), false),
                            chiffre("Utilisateurs", stats.path("utilisateurs").asText("0"), false)));
                    p.espace(18);
                    p.ajouter(tableauPlaces(places.path("elements")));
            }
        } catch (ApiClient.ErreurApi e) {
            p = new Pile();
            p.ajouter(titre());
            p.espace(20);
            p.ajouter(EtatVide.erreur("Impossible de charger l'administration", e.getMessage(),
                    new Bouton("Réessayer", Bouton.Style.NOIR).marges(11, 20).action(this::rafraichir)));
        }
        afficher(p);
    }

    private JComponent titre() {
        switch (section) {
            case UTILISATEURS:
                return UITheme.titrePage("Utilisateurs", "de la plateforme");
            case RESERVATIONS:
                return UITheme.titrePage("Toutes les", "réservations");
            default:
                return UITheme.titrePage("Places", "à vérifier");
        }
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

    // ---------- Réservations ----------

    private JComponent filtresReservations() {
        Selecteur filtres = new Selecteur(Bouton.Style.NOIR, Bouton.Style.BLANC);
        Ligne onglets = new Ligne(10);
        for (String[] f : FILTRES) {
            onglets.ajouter(filtres.ajouter(f[0]).marges(12, 20).taille(15.5f));
        }
        filtres.choisir(filtre);
        filtres.auChangement(i -> {
            filtre = i;
            try {
                chargerReservations();
            } catch (ApiClient.ErreurApi e) {
                JOptionPane.showMessageDialog(this, e.getMessage(), "Administration", JOptionPane.WARNING_MESSAGE);
            }
        });
        return onglets;
    }

    /** Charge les réservations du filtre choisi et remplace le tableau. */
    private void chargerReservations() {
        String statut = FILTRES[filtre][1];
        JsonNode page = GareoContext.getInstance().getApi()
                .get("/admin/reservations?taille=100" + (statut == null ? "" : "&statut=" + statut));
        Tableau t = new Tableau(new double[]{0.17, 0.2, 0.2, 0.12, 0.08, 0.11, 0.12}, true,
                "Conducteur", "Place", "Créneau", "Véhicule", "Montant", "Statut", "");
        LocalDateTime maintenant = Conversion.maintenant();
        for (JsonNode r : page.path("elements")) {
            JsonNode c = r.path("conducteur");
            JsonNode pl = r.path("place");
            LocalDateTime debut = ApiClient.date(r.path("debut"));
            String statutResa = r.path("statut").asText();
            JLabel conducteur = Tableau.cellule(c.path("prenom").asText() + " " + c.path("nom").asText(), true);
            conducteur.setToolTipText(c.path("email").asText());
            boolean annulable = ("EN_ATTENTE".equals(statutResa) || "CONFIRMEE".equals(statutResa))
                    && debut != null && debut.isAfter(maintenant);
            JComponent action = annulable
                    ? UITheme.lien("Annuler", 15, UITheme.ROUGE, () -> annulerReservation(r))
                    : new JLabel();
            t.ajouterLigne(conducteur,
                    Tableau.cellule(pl.path("parkingNom").asText() + " · " + pl.path("numero").asText(), false),
                    Tableau.cellule(Formats.creneau(debut, ApiClient.date(r.path("fin"))), false),
                    Tableau.cellule(r.path("vehicule").path("immatriculation").asText(), false),
                    Tableau.cellule(Formats.euros(r.path("prixTotalCentimes").asLong()), false),
                    Etiquette.statut(statutResa), action);
        }
        if (page.path("elements").isEmpty()) {
            t.ajouterMessage("Aucune réservation dans cette catégorie.");
        }
        long total = page.path("total").asLong();
        if (total > page.path("elements").size()) {
            t.ajouterMessage("… et " + (total - page.path("elements").size()) + " réservations plus anciennes");
        }
        zoneReservations.removeAll();
        zoneReservations.add(t);
        zoneReservations.revalidate();
        zoneReservations.repaint();
    }

    private void annulerReservation(JsonNode r) {
        JsonNode c = r.path("conducteur");
        String rembourse = "CONFIRMEE".equals(r.path("statut").asText()) ? " Le conducteur sera remboursé." : "";
        int choix = JOptionPane.showConfirmDialog(this, "Annuler la réservation de " + c.path("prenom").asText() + " "
                        + c.path("nom").asText() + " (" + r.path("place").path("parkingNom").asText() + ") ?" + rembourse,
                "Annuler la réservation", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            GareoContext.getInstance().getApi().post("/admin/reservations/" + r.path("id").asInt() + "/annulation", Map.of());
            chargerReservations();
        } catch (ApiClient.ErreurApi e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Administration", JOptionPane.WARNING_MESSAGE);
        }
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
