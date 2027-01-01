package com.parking.ui.gui.views;

import com.fasterxml.jackson.databind.JsonNode;
import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;
import com.parking.util.Conversion;

import javax.swing.*;
import java.awt.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Mes réservations (maquette p.7) : réservation en cours ou à venir, filtres, historique.
 * Données : GET /moi/reservations ; actions : POST /reservations/{id}/paiement et /annulation.
 */
public class ReservationsView extends JPanel implements Router.Rafraichissable {

    /** Une réservation de l'utilisateur connecté. */
    record Resa(int id, String statut, LocalDateTime debut, LocalDateTime fin, long prixCentimes, String place,
                String vehicule, LocalDateTime expireLe, JsonNode paiement, String placeExacte) {

        /** Place avec, si elle a été choisie (démo « choix de l'étage »), le niveau et la place exacte. */
        String placeComplete() {
            return placeExacte == null ? place : place + " · " + placeExacte;
        }

        boolean enCours(LocalDateTime maintenant) {
            return statut.equals("CONFIRMEE") && !debut.isAfter(maintenant) && fin.isAfter(maintenant);
        }

        boolean aVenir(LocalDateTime maintenant) {
            return debut.isAfter(maintenant);
        }
    }

    private final Consumer<Screen> navigate;
    private final JPanel conteneur = new JPanel(new BorderLayout());
    private final JPanel zoneTableau = new JPanel(new BorderLayout());
    private List<Resa> reservations = List.of();
    private int filtre = 0;

    // Minuteur de la carte noire, mis à jour toutes les 15 secondes
    private Resa vedette;
    private final JLabel minuteur = new JLabel();
    private final JLabel suffixe = UITheme.texte("", 16, false, UITheme.TEXTE_SUR_NOIR);
    private final Progression progression = new Progression();

    public ReservationsView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout());
        conteneur.setOpaque(false);
        zoneTableau.setOpaque(false);
        minuteur.setFont(UITheme.titre(60, false));
        minuteur.setForeground(Color.WHITE);
        suffixe.setBorder(BorderFactory.createEmptyBorder(18, 0, 0, 0));
        add(Page.defilante(conteneur, UITheme.FOND, 30, 48), BorderLayout.CENTER);
        new Timer(15_000, e -> {
            if (isShowing()) {
                majMinuteur();
            }
        }).start();
    }

    @Override
    public void rafraichir() {
        Pile p = new Pile();
        p.ajouter(UITheme.titrePage("Mes", "réservations"));
        p.espace(22);
        vedette = null;

        if (!GareoContext.getInstance().estConnecte()) {
            p.ajouter(EtatVide.carte("Connecte-toi pour voir tes réservations",
                    "Tes réservations, leurs paiements et leurs reçus sont rattachés à ton compte.",
                    new Bouton("Se connecter", Bouton.Style.NOIR).marges(11, 20).action(() -> {
                        GareoContext.getInstance().setInscriptionDemandee(false);
                        GareoContext.getInstance().setEcranApresConnexion(Screen.RESERVATIONS);
                        navigate.accept(Screen.AUTH);
                    })));
            afficher(p);
            return;
        }
        try {
            reservations = charger();
        } catch (ApiClient.ErreurApi e) {
            p.ajouter(EtatVide.erreur("Impossible de charger tes réservations", e.getMessage(),
                    new Bouton("Réessayer", Bouton.Style.NOIR).marges(11, 20).action(this::rafraichir)));
            afficher(p);
            return;
        }

        vedette = choisirVedette();
        if (vedette != null) {
            p.ajouter(carteVedette(vedette));
            p.espace(26);
        } else if (reservations.isEmpty()) {
            p.ajouter(EtatVide.carte("Aucune réservation pour l'instant",
                    "Cherche une place libre près de ta destination : elle apparaîtra ici une fois réservée.",
                    new Bouton("Chercher une place", Bouton.Style.NOIR).marges(11, 20).action(() -> navigate.accept(Screen.HOME))));
            afficher(p);
            return;
        }

        Selecteur filtres = new Selecteur(Bouton.Style.NOIR, Bouton.Style.BLANC);
        Ligne onglets = new Ligne(10);
        for (String f : new String[]{"Toutes", "À venir", "Terminées", "Annulées"}) {
            onglets.ajouter(filtres.ajouter(f).marges(12, 20).taille(15.5f));
        }
        filtres.choisir(filtre);
        filtres.auChangement(i -> {
            filtre = i;
            afficherTableau();
        });
        p.ajouter(onglets);
        p.espace(16);
        p.ajouter(zoneTableau);
        afficherTableau();
        afficher(p);
    }

    private void afficher(JComponent contenu) {
        conteneur.removeAll();
        conteneur.add(contenu);
        conteneur.revalidate();
        conteneur.repaint();
    }

    private List<Resa> charger() {
        List<Resa> liste = new ArrayList<>();
        for (JsonNode r : GareoContext.getInstance().getApi().get("/moi/reservations?taille=100").path("elements")) {
            JsonNode place = r.path("place");
            JsonNode v = r.path("vehicule");
            liste.add(new Resa(r.path("id").asInt(), r.path("statut").asText(),
                    ApiClient.date(r.path("debut")), ApiClient.date(r.path("fin")), r.path("prixTotalCentimes").asLong(),
                    place.path("parkingNom").asText() + " · " + place.path("numero").asText(),
                    v.path("marque").asText() + " " + v.path("modele").asText(),
                    ApiClient.date(r.path("expireLe")), r.path("paiement"),
                    GareoContext.getInstance().getPlaceExacte(r.path("id").asInt())));
        }
        return liste;
    }

    /** Réservation mise en avant : celle en cours, sinon la prochaine confirmée, sinon une réservation à payer. */
    private Resa choisirVedette() {
        LocalDateTime maintenant = Conversion.maintenant();
        Comparator<Resa> parDebut = Comparator.comparing(Resa::debut);
        return reservations.stream().filter(r -> r.enCours(maintenant)).findFirst()
                .or(() -> reservations.stream().filter(r -> r.statut().equals("CONFIRMEE") && r.aVenir(maintenant)).min(parDebut))
                .or(() -> reservations.stream().filter(r -> r.statut().equals("EN_ATTENTE")).min(parDebut))
                .orElse(null);
    }

    // ---------- Carte noire de la réservation en cours / à venir ----------

    private JComponent carteVedette(Resa r) {
        LocalDateTime maintenant = Conversion.maintenant();
        String etat = r.statut().equals("EN_ATTENTE") ? "En attente de paiement"
                : r.enCours(maintenant) ? "Confirmée · en cours" : "Confirmée · à venir";
        Pile infos = new Pile();
        infos.ajouterNaturel(new Etiquette(etat, r.statut().equals("EN_ATTENTE") ? Etiquette.Style.CONTOUR_GRIS : Etiquette.Style.LIME));
        infos.espace(10);
        JLabel nom = UITheme.titreSection(r.place(), 28);
        nom.setForeground(Color.WHITE);
        infos.ajouter(nom);
        infos.espace(4);
        infos.ajouter(UITheme.paragraphe((r.placeExacte() == null ? "" : "<b>" + r.placeExacte() + "</b> · ")
                        + r.vehicule() + " · " + Formats.creneau(r.debut(), r.fin()) + " · " + Formats.euros(r.prixCentimes()),
                15.5f, UITheme.TEXTE_SUR_NOIR, 480));

        Ligne temps = new Ligne(8);
        temps.ajouter(minuteur);
        temps.ajouter(suffixe);
        Pile chrono = new Pile();
        chrono.ajouter(temps);
        chrono.espace(6);
        chrono.ajouter(progression);
        majMinuteur();

        Ligne actions = new Ligne(10);
        if (r.statut().equals("EN_ATTENTE")) {
            actions.ajouter(new Bouton("Payer", Bouton.Style.LIME).marges(16, 24).taille(16).action(() -> payer(r)));
        } else if (r.enCours(maintenant)) {
            actions.ajouter(new Bouton("Suivi en direct", Bouton.Style.LIME).marges(16, 24).taille(16)
                    .action(() -> navigate.accept(Screen.LIVE)));
        }
        if (r.aVenir(maintenant)) {
            actions.ajouter(new Bouton("Annuler", Bouton.Style.SOMBRE).marges(16, 24).taille(16).action(() -> annuler(r)));
        }

        Ligne ligne = new Ligne(28);
        ligne.ajouterEtire(infos, 1);
        ligne.ajouterEtire(chrono, 1.25);
        ligne.ajouter(actions);

        Carte c = new CarteHachuree().marge(40, 28, 24, 28);
        c.add(ligne);
        return c;
    }

    /** « 2:46 restantes », « 1 j 3 h avant le début » ou « 12 min pour payer ». */
    private void majMinuteur() {
        if (vedette == null) {
            return;
        }
        LocalDateTime maintenant = Conversion.maintenant();
        Resa r = vedette;
        if (r.statut().equals("EN_ATTENTE") && r.expireLe() != null) {
            minuteur.setText(Duration.between(maintenant, r.expireLe()).toMinutes() + " min");
            suffixe.setText("pour payer");
            progression.setValeur(0);
        } else if (r.enCours(maintenant)) {
            Duration reste = Duration.between(maintenant, r.fin());
            minuteur.setText(String.format("%d:%02d", reste.toHours(), reste.toMinutesPart()));
            suffixe.setText("restantes");
            double total = Duration.between(r.debut(), r.fin()).toSeconds();
            progression.setValeur(Duration.between(r.debut(), maintenant).toSeconds() / Math.max(1, total));
        } else {
            minuteur.setText(Formats.duree(Duration.between(maintenant, r.debut())));
            suffixe.setText("avant le début");
            progression.setValeur(0);
        }
    }

    // ---------- Historique ----------

    private void afficherTableau() {
        LocalDateTime maintenant = Conversion.maintenant();
        Tableau t = new Tableau(new double[]{0.27, 0.27, 0.13, 0.085, 0.135, 0.11}, true,
                "Place", "Créneau", "Véhicule", "Montant", "Statut", "");
        int lignes = 0;
        for (Resa r : reservations) {
            boolean garder = filtre == 0
                    || (filtre == 1 && (r.statut().equals("EN_ATTENTE") || r.statut().equals("CONFIRMEE")))
                    || (filtre == 2 && r.statut().equals("TERMINEE"))
                    || (filtre == 3 && r.statut().equals("ANNULEE"));
            if (garder) {
                t.ajouterLigne(Tableau.cellule(r.placeComplete(), true), Tableau.cellule(Formats.creneau(r.debut(), r.fin()), false),
                        Tableau.cellule(r.vehicule(), false), Tableau.cellule(Formats.euros(r.prixCentimes()), false),
                        Etiquette.statut(r.statut()), action(r, maintenant));
                lignes++;
            }
        }
        if (lignes == 0) {
            t.ajouterMessage("Aucune réservation dans cette catégorie.");
        }
        zoneTableau.removeAll();
        zoneTableau.add(t);
        zoneTableau.revalidate();
        zoneTableau.repaint();
    }

    /** Lien d'action en fin de ligne selon le statut. */
    private JComponent action(Resa r, LocalDateTime maintenant) {
        switch (r.statut()) {
            case "EN_ATTENTE":
                return UITheme.lien("Payer", 15, UITheme.TEXTE, () -> payer(r));
            case "CONFIRMEE":
                return r.aVenir(maintenant)
                        ? UITheme.lien("Annuler", 15, UITheme.TEXTE, () -> annuler(r))
                        : UITheme.lien("Suivi", 15, UITheme.TEXTE, () -> navigate.accept(Screen.LIVE));
            case "TERMINEE":
                return UITheme.lien("Reçu", 15, UITheme.TEXTE, () -> recu(r));
            default:
                return UITheme.texte(r.paiement().isObject() ? "Remboursée" : "Non payée", 14.5f, false, UITheme.TEXTE_DOUX);
        }
    }

    // ---------- Actions ----------

    private void payer(Resa r) {
        int choix = JOptionPane.showConfirmDialog(this, "Payer " + Formats.euros(r.prixCentimes()) + " par carte •••• 4242 ?",
                "Payer la réservation", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            GareoContext.getInstance().getApi().post("/reservations/" + r.id() + "/paiement", Map.of("modePaiement", "CARTE_BANCAIRE"));
            JOptionPane.showMessageDialog(this, "Paiement accepté : ta réservation est confirmée.", "Paiement", JOptionPane.INFORMATION_MESSAGE);
        } catch (ApiClient.ErreurApi e) {
            String message = "PAIEMENT_REFUSE".equals(e.getCode())
                    ? "Paiement refusé par la banque : la réservation est annulée et la place est libérée." : e.getMessage();
            JOptionPane.showMessageDialog(this, message, "Paiement", JOptionPane.WARNING_MESSAGE);
        }
        rafraichir();
    }

    private void annuler(Resa r) {
        String rembourse = r.statut().equals("CONFIRMEE") ? " Elle sera remboursée." : "";
        int choix = JOptionPane.showConfirmDialog(this, "Annuler la réservation « " + r.placeComplete() + " » ?" + rembourse,
                "Annuler la réservation", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            GareoContext.getInstance().getApi().post("/reservations/" + r.id() + "/annulation", Map.of());
            JOptionPane.showMessageDialog(this, "Réservation annulée." + rembourse, "Annulation", JOptionPane.INFORMATION_MESSAGE);
        } catch (ApiClient.ErreurApi e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Annulation impossible", JOptionPane.WARNING_MESSAGE);
        }
        rafraichir();
    }

    private void recu(Resa r) {
        JsonNode p = r.paiement();
        String paiement = p.isObject()
                ? "Montant payé : " + Formats.euros(p.path("montantCentimes").asLong()) + " (" + Formats.modePaiement(p.path("modePaiement").asText())
                  + ")\nPayé le " + Formats.dateHeure(ApiClient.date(p.path("datePaiement")))
                : "Montant : " + Formats.euros(r.prixCentimes());
        JOptionPane.showMessageDialog(this, r.placeComplete() + "\n" + Formats.creneau(r.debut(), r.fin()) + "\n" + r.vehicule() + "\n\n" + paiement,
                "Reçu n° " + r.id(), JOptionPane.INFORMATION_MESSAGE);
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
        private double valeur;

        Progression() {
            setPreferredSize(new Dimension(480, 8));
        }

        void setValeur(double valeur) {
            this.valeur = Math.max(0, Math.min(1, valeur));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = UITheme.lisse(g0);
            g.setColor(new Color(0x2E2F2B));
            g.fillRoundRect(0, 0, getWidth(), 8, 8, 8);
            if (valeur > 0) {
                g.setColor(UITheme.LIME);
                g.fillRoundRect(0, 0, (int) Math.max(8, getWidth() * valeur), 8, 8, 8);
            }
            g.dispose();
        }
    }
}
