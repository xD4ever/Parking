package com.parking.ui.gui.views;

import com.fasterxml.jackson.databind.JsonNode;
import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;
import com.parking.util.Conversion;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Détail d'un parking et réservation (maquette p.6).
 * Données : GET /parkings/{id}/disponibilite (places du parking sur le créneau, pour le type du véhicule choisi)
 * et GET /moi/vehicules.
 * Réserver : POST /reservations avec parkingId (le serveur attribue une place libre adaptée au véhicule, EN_ATTENTE)
 * puis POST /reservations/{id}/paiement. Choisir sa place exacte : écran « Choisis ta place » (+1 €).
 * Invité : il choisit seulement un type de véhicule ; le paiement se fait après connexion (retour ici ensuite).
 */
public class PlaceDetailView extends JPanel implements Router.Rafraichissable {
    private static final String[] MODES = {"CARTE_BANCAIRE", "PAYPAL", "APPLE_PAY", "GOOGLE_PAY"};
    /** Types proposés à un invité (le dernier est le camion). */
    private static final String[] TYPES_INVITE = {"THERMIQUE", "ELECTRIQUE", "CAMION"};

    /** Un véhicule du conducteur connecté. */
    private record MonVehicule(String immatriculation, String marque, String modele, String type) {
        String nom() {
            return marque + " " + modele;
        }
    }

    /** Une place du parking sur le créneau demandé. */
    private record PlaceDuParking(String numero, String type, long tarifCentimes, boolean libre, boolean compatible) {
    }

    private final Consumer<Screen> navigate;
    private final JPanel conteneur = new JPanel(new BorderLayout());

    // Parking affiché et état pour le créneau demandé et le véhicule choisi
    private int idParking;
    private List<PlaceDuParking> places = List.of();
    private int placesLibres;
    private String numeroAttribue;
    private String typeAttribue;
    private long tarifCentimes;
    private long prixCentimes;
    private long supplementCentimes = 100;
    private boolean recharge;
    private boolean passe;
    private List<MonVehicule> vehicules = List.of();
    /** Type de véhicule choisi par l'invité (pré-rempli par la recherche). */
    private String typeInvite;
    private int modePaiement = 0;

    // Composants mis à jour quand on change de véhicule
    private final JLabel compatibilite = new JLabel();
    private final Carte barreCompatibilite = new Carte(UITheme.NOIR).rayon(22).marge(14, 22);
    private final Bouton payer = new Bouton("", Bouton.Style.NOIR).marges(19, 22).taille(18);
    private final JLabel moyen = UITheme.texte("", 16, true, UITheme.TEXTE);
    private JComboBox<String> choixVehicule;
    private Runnable actionPayer = () -> { };

    public PlaceDetailView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout());
        conteneur.setOpaque(false);
        compatibilite.setFont(UITheme.texte(16, false));
        compatibilite.setForeground(Color.WHITE);
        compatibilite.setIconTextGap(12);
        barreCompatibilite.add(compatibilite);
        payer.action(() -> actionPayer.run());
        add(Page.defilante(conteneur, UITheme.FOND, 22, 48), BorderLayout.CENTER);
    }

    @Override
    public void rafraichir() {
        GareoContext ctx = GareoContext.getInstance();
        Integer id = ctx.getParkingChoisi();
        // le lien « ‹ page précédente » est ajouté au-dessus par la fenêtre (GareoMainFrame)
        Pile page = new Pile();
        if (id == null) {
            page.ajouter(EtatVide.carte("Aucun parking choisi", "Choisis un parking dans les résultats de recherche.", null));
        } else {
            try {
                vehicules = chargerVehicules();
                if (typeInvite == null) {
                    typeInvite = ctx.getRecherche().typeVehicule();
                }
                MonVehicule v = vehiculeRetenu();
                String type = ctx.estInvite() ? typeInvite : v != null ? v.type() : ctx.getRecherche().typeVehicule();
                JsonNode dispo = ctx.getApi().get("/parkings/" + id + "/disponibilite?debut="
                        + ApiClient.enc(ApiClient.iso(ctx.getRecherche().debut())) + "&dureeHeures=" + ctx.getRecherche().heures()
                        + "&typeVehicule=" + type);
                page.ajouter(colonnes(dispo));
            } catch (ApiClient.ErreurApi e) {
                page.ajouter(EtatVide.erreur("Parking indisponible", e.getMessage(), null));
            }
        }
        conteneur.removeAll();
        conteneur.add(page);
        conteneur.revalidate();
        conteneur.repaint();
    }

    private List<MonVehicule> chargerVehicules() {
        List<MonVehicule> liste = new ArrayList<>();
        if (GareoContext.getInstance().estConnecte()) {
            try {
                for (JsonNode v : GareoContext.getInstance().getApi().get("/moi/vehicules")) {
                    liste.add(new MonVehicule(v.path("immatriculation").asText(), v.path("marque").asText(),
                            v.path("modele").asText(), v.path("typeVehicule").asText()));
                }
            } catch (ApiClient.ErreurApi ignore) {
                // session expirée : l'écran propose de se reconnecter
            }
        }
        return liste;
    }

    /** Véhicule choisi sur cette page (gardé dans le contexte), sinon le véhicule par défaut, sinon le premier. */
    private MonVehicule vehiculeRetenu() {
        GareoContext ctx = GareoContext.getInstance();
        for (String immat : new String[]{ctx.getVehiculeChoisi(), ctx.getVehiculeParDefaut()}) {
            for (MonVehicule v : vehicules) {
                if (v.immatriculation().equals(immat)) {
                    return v;
                }
            }
        }
        return vehicules.isEmpty() ? null : vehicules.get(0);
    }

    private JComponent colonnes(JsonNode dispo) {
        JsonNode parking = dispo.path("parking");
        idParking = parking.path("id").asInt();
        placesLibres = dispo.path("placesLibres").asInt();
        recharge = dispo.path("rechargeDisponible").asBoolean();
        supplementCentimes = dispo.path("supplementChoixPlaceCentimes").asLong(100);
        JsonNode attribuee = dispo.path("placeAttribuee");
        numeroAttribue = attribuee.isNull() || attribuee.isMissingNode() ? null : attribuee.path("numero").asText();
        typeAttribue = numeroAttribue == null ? null : attribuee.path("typePlace").asText();
        tarifCentimes = numeroAttribue == null ? 0 : attribuee.path("tarifHoraireCentimes").asLong();
        prixCentimes = dispo.path("prixTotalCentimes").asLong(0);
        List<PlaceDuParking> liste = new ArrayList<>();
        for (JsonNode p : dispo.path("places")) {
            liste.add(new PlaceDuParking(p.path("numero").asText(), p.path("typePlace").asText(),
                    p.path("tarifHoraireCentimes").asLong(), p.path("libre").asBoolean(), p.path("compatible").asBoolean()));
        }
        places = liste;

        GareoContext.Recherche r = GareoContext.getInstance().getRecherche();
        LocalDateTime debut = r.debut();
        LocalDateTime fin = debut.plusHours(r.heures());
        passe = debut.isBefore(Conversion.maintenant().minusMinutes(15));

        JPanel colonnes = new JPanel(new BorderLayout(30, 0));
        colonnes.setOpaque(false);
        colonnes.add(partieGauche(parking), BorderLayout.CENTER);
        JPanel droite = new JPanel(new BorderLayout());
        droite.setOpaque(false);
        droite.setBorder(new EmptyBorder(30, 0, 0, 0));
        droite.add(reservation(debut, fin, r.heures()), BorderLayout.NORTH);
        colonnes.add(droite, BorderLayout.EAST);
        majEtat();
        return colonnes;
    }

    // ---------- Colonne de gauche ----------

    private JComponent partieGauche(JsonNode parking) {
        Pile p = new Pile();
        p.ajouter(UITheme.titreSection(parking.path("nom").asText(), 44));
        p.espace(6);
        p.ajouter(UITheme.texte(parking.path("adresse").asText(), 17, false, UITheme.TEXTE_DOUX));
        p.espace(20);
        p.ajouter(new Illustration(places.stream().anyMatch(pl -> "ELECTRIQUE".equals(pl.type()))));
        p.espace(14);
        long tarifMin = places.stream().filter(pl -> pl.libre() && pl.compatible()).mapToLong(PlaceDuParking::tarifCentimes).min().orElse(0);
        p.ajouter(UITheme.grille(4, 12, info("Places", String.valueOf(places.size())),
                info("Libres pour toi", String.valueOf(placesLibres)),
                info("Tarif", placesLibres == 0 ? "—" : "dès " + Formats.tarif(tarifMin)),
                info("Recharge", places.stream().anyMatch(pl -> "ELECTRIQUE".equals(pl.type())) ? "Oui" : "Non")));
        p.espace(12);
        p.ajouter(barreCompatibilite);
        p.espace(14);

        StringBuilder texte = new StringBuilder("<b>Places du parking :</b> ");
        for (String type : new String[]{"STANDARD", "ELECTRIQUE", "CAMION"}) {
            List<String> numeros = places.stream().filter(pl -> pl.type().equals(type)).map(PlaceDuParking::numero).toList();
            if (!numeros.isEmpty()) {
                texte.append(Formats.typePlace(type).toLowerCase()).append(" (").append(String.join(", ", numeros)).append(") · ");
            }
        }
        if (texte.toString().endsWith(" · ")) {
            texte.setLength(texte.length() - 3);
        }
        texte.append("<br><b>Ta place :</b> attribuée à la réservation parmi les places libres adaptées à ton véhicule")
                .append(" (borne en priorité pour une voiture électrique). Pour la choisir toi-même sur le plan : +")
                .append(Formats.euros(supplementCentimes)).append(".")
                .append("<br><br>Le loueur te communique l'accès (code, badge ou clés) après le paiement.");
        Pile acces = new Pile();
        acces.ajouter(UITheme.titreSection("Places et accès", 20));
        acces.espace(10);
        acces.ajouter(UITheme.paragraphe(texte.toString(), 16, UITheme.TEXTE, 800));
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

    // ---------- Colonne de droite : réservation ----------

    private JComponent reservation(LocalDateTime debut, LocalDateTime fin, int heures) {
        Pile p = new Pile();
        p.ajouter(UITheme.titreSection("Réserver dans ce parking", 26));
        p.espace(16);
        p.ajouter(UITheme.grille(2, 12, boiteInfo("Arrivée", Formats.jourHeure(debut)),
                boiteInfo("Durée", heures + " h · fin " + Formats.heure(fin))));
        p.espace(20);

        boolean invite = GareoContext.getInstance().estInvite();
        String[] libelles;
        if (invite) {
            // invité : un type de véhicule (pré-rempli par la recherche) ; ses véhicules viendront après connexion
            libelles = new String[TYPES_INVITE.length];
            for (int i = 0; i < TYPES_INVITE.length; i++) {
                libelles[i] = "Voiture " + VehiculesView.libelleType(TYPES_INVITE[i]).toLowerCase();
            }
            libelles[TYPES_INVITE.length - 1] = "Camion";
        } else if (vehicules.isEmpty()) {
            libelles = new String[]{"Aucun véhicule enregistré"};
        } else {
            libelles = vehicules.stream()
                    .map(v -> v.nom() + " · " + v.immatriculation() + " (" + VehiculesView.libelleType(v.type()).toLowerCase() + ")")
                    .toArray(String[]::new);
        }
        choixVehicule = Champ.liste(UITheme.CHAMP, libelles);
        choixVehicule.setPreferredSize(new Dimension(100, 56));
        if (invite) {
            choixVehicule.setSelectedIndex(Math.max(0, Arrays.asList(TYPES_INVITE).indexOf(typeInvite)));
        } else if (vehicules.isEmpty()) {
            choixVehicule.setEnabled(false);
        } else {
            choixVehicule.setSelectedIndex(Math.max(0, vehicules.indexOf(vehiculeRetenu())));
        }
        // changer de véhicule change les places qui conviennent (et donc la place attribuée et le prix)
        choixVehicule.addActionListener(e -> {
            int i = choixVehicule.getSelectedIndex();
            if (invite) {
                typeInvite = TYPES_INVITE[Math.max(0, i)];
            } else if (i >= 0 && i < vehicules.size()) {
                GareoContext.getInstance().setVehiculeChoisi(vehicules.get(i).immatriculation());
            }
            SwingUtilities.invokeLater(this::rafraichir);
        });
        p.ajouter(UITheme.champ(invite ? "Type de véhicule" : "Véhicule", true, choixVehicule));
        p.espace(16);
        JSeparator sep = new JSeparator();
        sep.setForeground(UITheme.LIGNE);
        p.ajouter(sep);
        p.espace(12);
        String detailPrix = numeroAttribue == null ? "Aucune place libre pour ce véhicule"
                : Formats.euros(tarifCentimes) + " × " + heures + " h (place " + Formats.typePlace(typeAttribue).toLowerCase() + ")";
        p.ajouter(new Ligne(8).ajouter(UITheme.texte(detailPrix, 15, false, UITheme.TEXTE_DOUX))
                .pousser().ajouter(UITheme.texte(Formats.euros(prixCentimes), 15, false, UITheme.TEXTE)));
        p.espace(6);
        JLabel total = new JLabel(Formats.euros(prixCentimes));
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
        p.ajouter(payer);
        p.espace(12);
        if (invite) {
            Ligne inscription = new Ligne(6);
            inscription.ajouter(UITheme.texte("Pas encore de compte ?", 14.5f, false, UITheme.TEXTE_DOUX));
            inscription.ajouter(UITheme.lien("Créer un compte", 14.5f, UITheme.TEXTE, () -> seConnecter(true)));
            p.ajouterCentre(inscription);
            p.espace(12);
        }
        JLabel cadenas = new JLabel(Icones.cadenas(17, UITheme.TEXTE));
        cadenas.setVerticalAlignment(SwingConstants.TOP);
        Ligne note = new Ligne(10);
        note.ajouter(cadenas);
        note.ajouter(UITheme.paragraphe("Une place libre t'est attribuée et bloquée pendant le paiement (réservation "
                + "« en attente »). Si le paiement est refusé, elle est annulée et la place se libère.", 13.5f, UITheme.TEXTE_DOUX, 360));
        p.ajouter(note);

        Carte c = new Carte(UITheme.BLANC).marge(26, 24);
        c.add(p);
        c.largeur(470);
        return c;
    }

    private MonVehicule vehiculeChoisi() {
        int i = choixVehicule == null ? -1 : choixVehicule.getSelectedIndex();
        return i >= 0 && i < vehicules.size() ? vehicules.get(i) : null;
    }

    /** Le parking a-t-il au moins une place (libre ou non) qui convient à ce type de véhicule ? */
    private boolean parkingAdapte() {
        return places.stream().anyMatch(PlaceDuParking::compatible);
    }

    /** Message sous les informations (vert/rouge) et bouton de paiement, selon le créneau, le véhicule et les places libres. */
    private void majEtat() {
        boolean invite = GareoContext.getInstance().estInvite();
        MonVehicule v = vehiculeChoisi();
        String sujet = invite
                ? ("CAMION".equals(typeInvite) ? "un camion" : "une voiture " + VehiculesView.libelleType(typeInvite).toLowerCase())
                : v == null ? null : "ta <b>" + v.nom() + "</b>";
        if (passe) {
            bloquer("Ce créneau est déjà passé : modifie ta recherche.");
        } else if (!invite && v == null) {
            barre(UITheme.NOIR, null, "Ajoute ton véhicule dans ton profil pour pouvoir réserver.");
            bouton("Ajouter un véhicule", true, () -> navigate.accept(Screen.PROFILE));
        } else if (!parkingAdapte()) {
            bloquer("Aucune place de ce parking ne convient à " + sujet.replaceFirst("^(un|une) ", "$1 <b>")
                    + (invite ? "</b>" : "") + ".");
        } else if (placesLibres == 0) {
            bloquer("Ce parking est complet sur ton créneau pour " + sujet.replaceFirst("^(un|une) ", "$1 <b>")
                    + (invite ? "</b>" : "") + " : essaie un autre horaire.");
        } else {
            String libres = placesLibres + (placesLibres > 1 ? " places libres" : " place libre");
            String bornes = recharge ? " · recharge disponible" : "";
            barre(UITheme.NOIR, Icones.coche(18, UITheme.LIME), libres + " pour " + sujet.replaceFirst("^(un|une) ", "$1 <b>")
                    + (invite ? "</b>" : "") + bornes + ".");
            if (invite) {
                bouton("Se connecter pour réserver · " + Formats.euros(prixCentimes), true, () -> seConnecter(false));
            } else {
                bouton("Réserver et payer " + Formats.euros(prixCentimes), true, () -> reserver(v));
            }
        }
    }

    private void bloquer(String message) {
        barre(UITheme.ROUGE, null, message);
        bouton("Réserver et payer " + Formats.euros(prixCentimes), false, () -> { });
    }

    private void barre(Color fond, Icon icone, String html) {
        barreCompatibilite.setFond(fond);
        compatibilite.setIcon(icone);
        compatibilite.setText("<html>" + html + "</html>");
    }

    private void bouton(String texte, boolean actif, Runnable action) {
        payer.setText(texte);
        payer.setEnabled(actif);
        actionPayer = action;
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
        moyen.setText(libelleMode(modePaiement));
        Ligne l = new Ligne(14);
        l.ajouter(carteBancaire);
        l.ajouter(moyen);
        l.pousser();
        l.ajouter(UITheme.lien("Changer", 14, UITheme.TEXTE_DOUX, this::changerMoyen));
        Carte c = new Carte(UITheme.BLANC).rayon(18).bord(UITheme.NOIR, 1.5f).marge(12, 16);
        c.add(l);
        return c;
    }

    private static String libelleMode(int index) {
        return index == 0 ? "Carte •••• 4242" : Formats.modePaiement(MODES[index]);
    }

    private void changerMoyen() {
        String[] choix = new String[MODES.length];
        for (int i = 0; i < MODES.length; i++) {
            choix[i] = libelleMode(i);
        }
        Object r = JOptionPane.showInputDialog(this, "Moyen de paiement :", "Moyen de paiement",
                JOptionPane.QUESTION_MESSAGE, null, choix, choix[modePaiement]);
        for (int i = 0; i < choix.length; i++) {
            if (choix[i].equals(r)) {
                modePaiement = i;
                moyen.setText(libelleMode(i));
            }
        }
    }

    /** Option « Choisir ma place exacte » : ouvre le plan du parking (supplément ajouté au prix). */
    private JComponent optionPlaceExacte() {
        Ligne l = new Ligne(10);
        l.ajouterEtire(UITheme.paragraphe("<b>Choisir ma place exacte (étage, borne, ascenseur) · +"
                + Formats.euros(supplementCentimes) + "</b>", 15, UITheme.TEXTE, 300));
        l.ajouter(new Etiquette("Option", Etiquette.Style.NOIR_LIME));
        Carte c = new Carte(null).rayon(18).pointille(UITheme.NOIR).marge(12, 16);
        c.add(l);
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                MonVehicule v = vehiculeChoisi();
                GareoContext.getInstance().setVehiculeChoisi(v == null ? null : v.immatriculation());
                navigate.accept(Screen.FUTURE);
            }
        });
        return c;
    }

    // ---------- Actions ----------

    /** Ouvre la connexion (ou l'inscription) en revenant ensuite sur ce parking. */
    private void seConnecter(boolean inscription) {
        GareoContext.getInstance().setInscriptionDemandee(inscription);
        GareoContext.getInstance().setEcranApresConnexion(Screen.DETAIL);
        navigate.accept(Screen.AUTH);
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

    /** Réserve dans le parking (le serveur attribue la place, EN_ATTENTE) puis la paie. */
    private void reserver(MonVehicule v) {
        ApiClient api = GareoContext.getInstance().getApi();
        GareoContext.Recherche r = GareoContext.getInstance().getRecherche();
        JsonNode reservation;
        try {
            reservation = api.post("/reservations", Map.of("parkingId", idParking, "immatriculation", v.immatriculation(),
                    "debut", ApiClient.iso(r.debut()), "dureeHeures", r.heures()));
        } catch (ApiClient.ErreurApi e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Réservation impossible", JOptionPane.WARNING_MESSAGE);
            rafraichir();
            return;
        }
        String place = reservation.path("place").path("numero").asText();
        try {
            api.post("/reservations/" + reservation.path("id").asInt() + "/paiement", Map.of("modePaiement", MODES[modePaiement]));
            JOptionPane.showMessageDialog(this, "Paiement accepté : ta réservation est confirmée.\nTa place : " + place + ".",
                    "Réservation", JOptionPane.INFORMATION_MESSAGE);
            navigate.accept(Screen.RESERVATIONS);
        } catch (ApiClient.ErreurApi e) {
            String message = "PAIEMENT_REFUSE".equals(e.getCode())
                    ? "Paiement refusé par la banque : la réservation est annulée et la place est libérée."
                    : e.getMessage() + "\nTa réservation reste en attente : tu peux la payer depuis « Mes réservations ».";
            JOptionPane.showMessageDialog(this, message, "Paiement", JOptionPane.WARNING_MESSAGE);
            rafraichir();
        }
    }

    /** Dessin de la place vue du dessus : bandeau hachuré, marquages, voiture, borne si la place est électrique. */
    private static class Illustration extends JComponent {
        private final boolean borne;

        Illustration(boolean borne) {
            this.borne = borne;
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
            if (borne) {
                int bx = droite + 44;
                g.setColor(UITheme.NOIR);
                g.fillOval(bx, 60, 58, 58);
                Icones.eclair(26, UITheme.LIME).paintIcon(this, g, bx + 16, 76);
            }
            g.dispose();
        }
    }
}
