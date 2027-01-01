package com.parking.ui.gui.views;

import com.fasterxml.jackson.databind.JsonNode;
import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Choisir sa place exacte dans le parking ouvert sur la page de détail (maquette p.17), en option (+1 € par défaut).
 * Les places sont les vraies places du parking (GET /parkings/{id}/disponibilite), réparties sur les 3 niveaux du
 * plan ; les cases restantes sont dessinées comme occupées. « Réserver » envoie la place choisie avec choixPlace=true
 * (le supplément est ajouté par l'API), puis, pour la démo, confirme sans paiement
 * (POST /reservations/{id}/confirmation-demo).
 */
public class VisionFutureView extends JPanel implements Router.Rafraichissable {
    /** Une place réelle du parking ; dispo = libre sur le créneau et compatible avec le véhicule. */
    private record PlaceReelle(int id, String numero, String type, long tarifCentimes, boolean dispo) {
    }

    /** Une case du plan : une place réelle, ou "X" (occupée), "ASC" (ascenseur), "SORTIE" (sortie piétons). */
    private record Case(PlaceReelle place, String code) {
    }

    private static final String[] NOMS_NIVEAUX = {"-1", "-2", "-3"};
    private static final String[] ALLEES = {"A", "B", "C"};
    /** Ordre de remplissage des cases utilisables d'un niveau : {rangée (0 = haut, 1 = bas), colonne}. */
    private static final int[][] ORDRE_CASES = {{0, 1}, {0, 2}, {1, 1}, {0, 4}, {1, 3}, {0, 5}, {1, 4}, {0, 0}, {1, 0}, {0, 3}};

    private final Consumer<Screen> navigate;
    private final Case[][][] plans = new Case[3][2][6];
    private final int[] libresParNiveau = new int[3];
    private int niveau = 0;
    private PlaceReelle placeChoisie;

    private Integer idParking;
    private String nomParking = "";
    private int heures;
    private long supplementCentimes = 100;
    private String immatriculation;
    private String messageVehicule;

    private final Bouton reserver = new Bouton("", Bouton.Style.LIME).marges(19, 26).taille(17);
    private final JLabel titrePlan = UITheme.titreSection("", 27);
    private final JLabel sousTitre = UITheme.texte("", 15.5f, false, UITheme.TEXTE_SUR_NOIR);
    private final JLabel libelleStationnement = UITheme.texte("", 16.5f, false, Color.WHITE);
    private final JLabel montantStationnement = UITheme.texte("", 16.5f, false, Color.WHITE);
    private final JLabel montantOption = UITheme.texte("", 16.5f, true, UITheme.LIME);
    private final JLabel remarque = UITheme.texte(" ", 14.5f, false, UITheme.TEXTE_SUR_NOIR);
    private final Niveaux niveaux = new Niveaux();
    private final Selecteur choixNiveau = new Selecteur(Bouton.Style.LIME, Bouton.Style.SOMBRE_PLEIN);
    private final PlanAllee planAllee = new PlanAllee();

    public VisionFutureView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout());
        vider();

        JPanel colonnes = new JPanel(new BorderLayout(24, 0));
        colonnes.setOpaque(false);
        JPanel gauche = new JPanel(new BorderLayout());
        gauche.setOpaque(false);
        gauche.add(etages(), BorderLayout.NORTH);
        colonnes.add(gauche, BorderLayout.WEST);
        JPanel droite = new JPanel(new BorderLayout());
        droite.setOpaque(false);
        droite.add(plan(), BorderLayout.NORTH);
        colonnes.add(droite, BorderLayout.CENTER);

        Pile p = new Pile();
        p.ajouter(colonnes);
        add(Page.defilante(p, UITheme.NOIR, 26, 48), BorderLayout.CENTER);
    }

    // ---------- Données ----------

    /** Recharge les places du parking ouvert sur la page de détail, pour le créneau et le véhicule. */
    @Override
    public void rafraichir() {
        GareoContext ctx = GareoContext.getInstance();
        idParking = ctx.getParkingChoisi();
        heures = ctx.getRecherche().heures();
        messageVehicule = null;
        List<PlaceReelle> places = new ArrayList<>();
        Integer idAttribuee = null;
        if (idParking != null) {
            try {
                String type = typeVehicule(ctx);
                JsonNode d = ctx.getApi().get("/parkings/" + idParking + "/disponibilite?debut="
                        + ApiClient.enc(ApiClient.iso(ctx.getRecherche().debut())) + "&dureeHeures=" + heures
                        + (type == null ? "" : "&typeVehicule=" + type));
                nomParking = d.path("parking").path("nom").asText();
                supplementCentimes = d.path("supplementChoixPlaceCentimes").asLong(100);
                for (JsonNode p : d.path("places")) {
                    places.add(new PlaceReelle(p.path("id").asInt(), p.path("numero").asText(), p.path("typePlace").asText(),
                            p.path("tarifHoraireCentimes").asLong(), p.path("libre").asBoolean() && p.path("compatible").asBoolean()));
                }
                if (!d.path("placeAttribuee").isNull()) {
                    idAttribuee = d.path("placeAttribuee").path("id").asInt();
                }
            } catch (ApiClient.ErreurApi e) {
                idParking = null;
                messageVehicule = e.getMessage();
            }
        }
        repartir(places);

        // place proposée par défaut : celle que l'API attribuerait sans choix, sinon la première disponible
        placeChoisie = null;
        int niveauInitial = 0;
        for (int n = 0; n < 3; n++) {
            for (Case[] rangee : plans[n]) {
                for (Case c : rangee) {
                    boolean candidate = c.place() != null && c.place().dispo();
                    if (candidate && (placeChoisie == null || (idAttribuee != null && c.place().id() == idAttribuee))) {
                        placeChoisie = c.place();
                        niveauInitial = n;
                    }
                }
            }
        }
        sousTitre.setText((nomParking.isEmpty() ? "Parking" : nomParking) + " · " + places.size()
                + (places.size() > 1 ? " places" : " place") + " sur 3 niveaux");
        List<Bouton> boutons = choixNiveau.getBoutons();
        for (int n = 0; n < 3; n++) {
            boutons.get(n).setText("<html><center>" + NOMS_NIVEAUX[n] + "<br><font size='3'>" + libresParNiveau[n]
                    + (libresParNiveau[n] > 1 ? " libres" : " libre") + "</font></center></html>");
        }
        choixNiveau.choisir(niveauInitial);
        majResume();
    }

    /** Type du véhicule qui occupera la place : celui choisi sur la page de détail, ou celui de la recherche. */
    private String typeVehicule(GareoContext ctx) {
        immatriculation = null;
        if (ctx.estInvite()) {
            return ctx.getRecherche().typeVehicule();
        }
        String premier = null;
        String type = null;
        for (JsonNode v : ctx.getApi().get("/moi/vehicules")) {
            String immat = v.path("immatriculation").asText();
            if (immat.equals(ctx.getVehiculeChoisi()) || (immatriculation == null && immat.equals(ctx.getVehiculeParDefaut()))) {
                immatriculation = immat;
                type = v.path("typeVehicule").asText();
            }
            if (premier == null) {
                premier = immat;
                if (immatriculation == null) {
                    type = v.path("typeVehicule").asText();
                }
            }
        }
        if (immatriculation == null) {
            immatriculation = premier;
        }
        if (immatriculation == null) {
            messageVehicule = "Ajoute un véhicule dans ton profil pour réserver.";
            return ctx.getRecherche().typeVehicule();
        }
        return type;
    }

    /** Répartit les places réelles sur les 3 niveaux (à tour de rôle), dans l'ordre des numéros. */
    private void repartir(List<PlaceReelle> places) {
        vider();
        List<PlaceReelle> triees = new ArrayList<>(places);
        triees.sort((a, b) -> a.numero().compareToIgnoreCase(b.numero()));
        int[] rempli = new int[3];
        for (int i = 0; i < triees.size(); i++) {
            int n = i % 3;
            if (rempli[n] >= ORDRE_CASES.length) {
                continue; // plus de 30 places : seules les 30 premières figurent sur le plan
            }
            int[] pos = ORDRE_CASES[rempli[n]++];
            PlaceReelle p = triees.get(i);
            plans[n][pos[0]][pos[1]] = new Case(p, "PLACE");
            if (p.dispo()) {
                libresParNiveau[n]++;
            }
        }
    }

    private void vider() {
        for (int n = 0; n < 3; n++) {
            libresParNiveau[n] = 0;
            for (int r = 0; r < 2; r++) {
                for (int c = 0; c < 6; c++) {
                    plans[n][r][c] = new Case(null, "X");
                }
            }
            plans[n][1][2] = new Case(null, "ASC");
            plans[n][1][5] = new Case(null, "SORTIE");
        }
    }

    private void majResume() {
        titrePlan.setText("Niveau " + NOMS_NIVEAUX[niveau] + " · allée " + ALLEES[niveau]);
        long tarif = placeChoisie == null ? 0 : placeChoisie.tarifCentimes();
        libelleStationnement.setText("Stationnement " + heures + " h × " + Formats.euros(tarif));
        montantStationnement.setText(Formats.euros(tarif * heures));
        montantOption.setText("+ " + Formats.euros(supplementCentimes));
        if (idParking == null) {
            reserver.setText("Choisis d'abord un parking");
            reserver.setEnabled(false);
        } else if (placeChoisie == null) {
            reserver.setText(libresParNiveau[0] + libresParNiveau[1] + libresParNiveau[2] == 0
                    ? "Aucune place libre pour ton véhicule" : "Choisis une place libre");
            reserver.setEnabled(false);
        } else {
            reserver.setText("Réserver " + placeChoisie.numero() + " · " + Formats.euros(tarif * heures + supplementCentimes));
            reserver.setEnabled(true);
        }
        remarque.setText(messageVehicule != null ? messageVehicule
                : libresParNiveau[niveau] == 0 ? "Aucune place libre pour ton véhicule à ce niveau : essaie un autre étage."
                : "Clique sur une place libre pour la choisir.");
        planAllee.repaint();
    }

    // ---------- Réservation ----------

    /**
     * Réserve la place choisie (avec le supplément) pour le créneau recherché, puis, pour la démo, la confirme
     * sans paiement et ouvre « Mes réservations ».
     */
    private void reserverDemo() {
        GareoContext ctx = GareoContext.getInstance();
        if (ctx.estInvite()) {
            ctx.setEcranApresConnexion(Screen.FUTURE);
            ctx.setInscriptionDemandee(false);
            navigate.accept(Screen.AUTH);
            return;
        }
        if (immatriculation == null) {
            JOptionPane.showMessageDialog(this, "Ajoute un véhicule dans ton profil pour réserver.", "Réserver",
                    JOptionPane.INFORMATION_MESSAGE);
            navigate.accept(Screen.PROFILE);
            return;
        }
        ApiClient api = ctx.getApi();
        GareoContext.Recherche r = ctx.getRecherche();
        JsonNode reservation;
        try {
            reservation = api.post("/reservations", Map.of("placeId", placeChoisie.id(), "immatriculation", immatriculation,
                    "debut", ApiClient.iso(r.debut()), "dureeHeures", r.heures(), "choixPlace", true));
        } catch (ApiClient.ErreurApi e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Réservation impossible", JOptionPane.WARNING_MESSAGE);
            rafraichir();
            return;
        }
        int id = reservation.path("id").asInt();
        try {
            reservation = api.post("/reservations/" + id + "/confirmation-demo", Map.of());
        } catch (ApiClient.ErreurApi e) {
            JOptionPane.showMessageDialog(this, e.getMessage() + "\nTa réservation reste en attente : "
                    + "tu peux la payer depuis « Mes réservations ».", "Démo", JOptionPane.WARNING_MESSAGE);
            navigate.accept(Screen.RESERVATIONS);
            return;
        }
        ctx.setPlaceExacte(id, "niveau " + NOMS_NIVEAUX[niveau]);
        JOptionPane.showMessageDialog(this, "Réservation confirmée (démo : aucun paiement effectué).\n\n"
                        + nomParking + " · place " + placeChoisie.numero() + " · niveau " + NOMS_NIVEAUX[niveau] + "\n"
                        + Formats.creneau(ApiClient.date(reservation.path("debut")), ApiClient.date(reservation.path("fin"))) + "\n"
                        + "Montant : " + Formats.euros(reservation.path("prixTotalCentimes").asLong())
                        + " (dont " + Formats.euros(supplementCentimes) + " pour le choix de la place)\n"
                        + "Véhicule : " + immatriculation,
                "Réservation confirmée", JOptionPane.INFORMATION_MESSAGE);
        navigate.accept(Screen.RESERVATIONS);
    }

    // ---------- Choix de l'étage ----------

    private JComponent etages() {
        Pile p = new Pile();
        JLabel titre = new JLabel("<html><nobr>Choisis <b>ta place</b></nobr></html>");
        titre.setFont(UITheme.titre(40, false));
        titre.setForeground(Color.WHITE);
        p.ajouter(titre);
        p.espace(4);
        p.ajouter(sousTitre);
        p.espace(10);
        p.ajouter(niveaux);
        p.espace(8);

        JPanel boutons = UITheme.grille(3, 10);
        for (String n : NOMS_NIVEAUX) {
            boutons.add(choixNiveau.ajouter("<html><center>" + n + "<br><font size='3'>0 libre</font></center></html>")
                    .rayon(20).marges(10, 8).taille(15.5f));
        }
        choixNiveau.auChangement(i -> {
            niveau = i;
            niveaux.selection = i;
            niveaux.repaint();
            // la place choisie reste choisie si elle est à ce niveau, sinon la première place libre du niveau
            if (placeChoisie == null || !estAuNiveau(placeChoisie, i)) {
                placeChoisie = premiereLibre(i);
            }
            majResume();
        });
        p.ajouter(boutons);
        p.espace(22);
        Pile info = new Pile();
        info.ajouter(UITheme.paragraphe("<b>Sans choisir ta place</b>, une place libre adaptée à ton véhicule t'est "
                + "attribuée à la réservation. Ici, tu choisis la tienne pour " + Formats.euros(supplementCentimes) + " de plus.",
                14.5f, UITheme.TEXTE_SUR_NOIR, 360));
        p.ajouter(info);

        Carte c = new Carte(UITheme.SOMBRE_CARTE).rayon(34).marge(26, 24);
        c.add(p);
        c.largeur(426);
        return c;
    }

    private boolean estAuNiveau(PlaceReelle place, int n) {
        for (Case[] rangee : plans[n]) {
            for (Case c : rangee) {
                if (c.place() != null && c.place().id() == place.id()) {
                    return true;
                }
            }
        }
        return false;
    }

    private PlaceReelle premiereLibre(int n) {
        for (int[] pos : ORDRE_CASES) {
            Case c = plans[n][pos[0]][pos[1]];
            if (c.place() != null && c.place().dispo()) {
                return c.place();
            }
        }
        return null;
    }

    // ---------- Plan de l'allée ----------

    private JComponent plan() {
        Ligne titre = new Ligne(10);
        titrePlan.setForeground(Color.WHITE);
        titre.ajouter(titrePlan);
        titre.pousser();
        titre.ajouter(UITheme.texte("ENTRÉE ↓ · SORTIE →", 14, false, UITheme.TEXTE_SUR_NOIR));

        Ligne legende = new Ligne(20);
        legende.ajouter(legende("Indisponible", 0));
        legende.ajouter(legende("Borne", 1));
        legende.ajouter(legende("Ta place", 2));

        Pile libelles = new Pile();
        libelles.ajouter(libelleStationnement);
        libelles.espace(6);
        libelles.ajouter(UITheme.texte("Choix de la place exacte (option)", 16.5f, false, Color.WHITE));
        Pile montants = new Pile();
        montants.ajouterDroite(montantStationnement);
        montants.espace(6);
        montants.ajouterDroite(montantOption);
        reserver.action(this::reserverDemo);
        Ligne total = new Ligne(20);
        total.ajouterEtire(libelles);
        total.ajouter(montants);
        total.ajouter(reserver);
        Carte carteTotal = new Carte(UITheme.NOIR).rayon(24).marge(18, 20);
        carteTotal.add(total);

        Pile p = new Pile();
        p.ajouter(titre);
        p.espace(12);
        p.ajouter(planAllee);
        p.espace(14);
        p.ajouter(legende);
        p.espace(8);
        p.ajouter(remarque);
        p.espace(12);
        p.ajouter(carteTotal);
        Carte c = new Carte(UITheme.SOMBRE_CARTE).rayon(34).marge(24, 24);
        c.add(p);
        return c;
    }

    private static JComponent legende(String texte, int type) {
        JLabel l = UITheme.texte(texte, 15, false, UITheme.TEXTE_SUR_NOIR);
        l.setIconTextGap(8);
        l.setIcon(new Icon() {
            public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = UITheme.lisse(g0);
                if (type == 0) {
                    UITheme.hachures(g, x, y, 16, 16, UITheme.NOIR, UITheme.LIME, 8);
                } else if (type == 1) {
                    g.setColor(UITheme.LIME);
                    g.setStroke(new BasicStroke(1.8f));
                    g.drawOval(x + 1, y + 1, 14, 14);
                } else {
                    g.setColor(UITheme.LIME);
                    g.fillRoundRect(x, y, 16, 16, 4, 4);
                }
                g.dispose();
            }

            public int getIconWidth() { return 16; }

            public int getIconHeight() { return 16; }
        });
        return l;
    }

    /** Trois plateaux superposés vus en perspective ; le niveau choisi est en lime. */
    private static class Niveaux extends JComponent {
        int selection = 0;

        Niveaux() {
            setPreferredSize(new Dimension(360, 320));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = UITheme.lisse(g0);
            int cx = getWidth() / 2;
            for (int i = 0; i < 3; i++) {
                int cy = 70 + i * 92;
                boolean actif = i == selection;
                Path2D losange = new Path2D.Double();
                losange.moveTo(cx, cy - 62);
                losange.lineTo(cx + 142, cy);
                losange.lineTo(cx, cy + 62);
                losange.lineTo(cx - 142, cy);
                losange.closePath();
                if (actif) {
                    g.setColor(new Color(220, 242, 71, 40));
                    g.setStroke(new BasicStroke(18, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(losange);
                }
                g.setColor(actif ? UITheme.LIME : new Color(0x1F1F1D));
                g.fill(losange);
                g.setColor(actif ? new Color(0xB8CC34) : new Color(0x3A3B36));
                g.setStroke(new BasicStroke(1.2f));
                g.draw(losange);
                // lignes de places
                Shape clip = g.getClip();
                g.clip(losange);
                for (int k = -4; k <= 4; k++) {
                    g.drawLine(cx - 142 + k * 32, cy - 70, cx + k * 32, cy + 70);
                }
                g.setClip(clip);
            }
            g.dispose();
        }
    }

    /** Plan de l'allée du niveau choisi : places libres (cliquables), indisponibles (hachurées), bornes, ta place. */
    private class PlanAllee extends JComponent {

        PlanAllee() {
            setPreferredSize(new Dimension(600, 300));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int col = Math.min(e.getX() * 6 / Math.max(1, getWidth()), 5);
                    Case c = plans[niveau][e.getY() < getHeight() / 2 ? 0 : 1][col];
                    if (c.place() != null && c.place().dispo()) {
                        placeChoisie = c.place();
                        majResume();
                    }
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = UITheme.lisse(g0);
            int w = getWidth();
            int lc = w / 6;
            int hc = 104;
            int yHaut = 0;
            int yBas = getHeight() - hc;
            Stroke pointille = new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{4, 4}, 0);
            g.setColor(new Color(0x3A3B36));
            g.setStroke(pointille);
            g.drawLine(0, yHaut, w, yHaut);
            g.drawLine(0, yHaut + hc + 18, w, yHaut + hc + 18);
            g.drawLine(0, yBas - 18, w, yBas - 18);
            for (int i = 1; i < 6; i++) {
                g.drawLine(i * lc, yHaut, i * lc, yHaut + hc + 18);
                g.drawLine(i * lc, yBas - 18, i * lc, getHeight());
            }
            // flèches de circulation
            g.setColor(UITheme.LIME);
            g.setFont(UITheme.texte(18, false));
            int yFleches = getHeight() / 2 + 6;
            for (int i = 0; i < 5; i++) {
                g.drawString("→", w / 2 - 70 + i * 32, yFleches);
            }
            for (int i = 0; i < 6; i++) {
                dessinerCase(g, plans[niveau][0][i], i * lc, yHaut, lc, hc, true);
                dessinerCase(g, plans[niveau][1][i], i * lc, yBas, lc, hc, false);
            }
            g.dispose();
        }

        private void dessinerCase(Graphics2D g, Case c, int x, int y, int w, int h, boolean enHaut) {
            g.setFont(UITheme.texte(13.5f, false));
            switch (c.code()) {
                case "ASC" -> {
                    g.setColor(new Color(0x262624));
                    g.fillRect(x, y, w, h);
                    Icones.ascenseur(18, Color.WHITE).paintIcon(this, g, x + w / 2 - 50, y + h / 2 - 9);
                    g.setColor(Color.WHITE);
                    g.setFont(UITheme.texte(15.5f, true));
                    g.drawString("Ascenseur", x + w / 2 - 24, y + h / 2 + 6);
                    return;
                }
                case "SORTIE" -> {
                    g.setColor(new Color(0xD8D9D3));
                    g.setFont(UITheme.texte(15, true));
                    FontMetrics fm = g.getFontMetrics();
                    g.drawString("Sortie piétons", x + (w - fm.stringWidth("Sortie piétons")) / 2, y + h / 2 + 5);
                    return;
                }
                case "X" -> {
                    UITheme.hachures(g, x, y, w, h, UITheme.NOIR, UITheme.LIME, 28);
                    return;
                }
                default -> {
                }
            }
            PlaceReelle p = c.place();
            if (!p.dispo()) {
                // place réelle déjà prise, fermée sur ce créneau ou incompatible avec le véhicule
                UITheme.hachures(g, x, y, w, h, UITheme.NOIR, new Color(0x6B7A1F), 28);
                g.setColor(Color.WHITE);
                g.setFont(UITheme.texte(13, true));
                g.drawString(p.numero(), x + 8, enHaut ? y + h - 8 : y + h - 10);
                return;
            }
            if (placeChoisie != null && p.id() == placeChoisie.id()) {
                g.setColor(UITheme.LIME);
                g.fillRect(x, y, w, h);
                g.setColor(UITheme.NOIR);
                g.setFont(UITheme.texte(16, true));
                FontMetrics fm = g.getFontMetrics();
                g.drawString(p.numero(), x + (w - fm.stringWidth(p.numero())) / 2, y + h / 2);
                g.setFont(UITheme.texte(13, true));
                fm = g.getFontMetrics();
                g.drawString("ta place", x + (w - fm.stringWidth("ta place")) / 2, y + h / 2 + 18);
                return;
            }
            if ("ELECTRIQUE".equals(p.type())) {
                g.setColor(UITheme.LIME);
                g.setStroke(new BasicStroke(1.8f));
                g.drawOval(x + w / 2 - 19, y + 20, 38, 38);
                Icones.eclair(18, UITheme.LIME).paintIcon(this, g, x + w / 2 - 9, y + 30);
                g.setColor(UITheme.TEXTE_SUR_NOIR);
                FontMetrics fm = g.getFontMetrics();
                g.drawString(p.numero(), x + (w - fm.stringWidth(p.numero())) / 2, y + 78);
                return;
            }
            g.setColor(UITheme.TEXTE_SUR_NOIR);
            g.drawString(p.numero(), x + 10, enHaut ? y + h - 4 : y + h - 10);
            g.setFont(UITheme.texte(12.5f, false));
            g.drawString(Formats.tarif(p.tarifCentimes()), x + 10, enHaut ? y + 20 : y + 18);
        }
    }
}
