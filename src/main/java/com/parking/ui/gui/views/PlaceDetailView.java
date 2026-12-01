package com.parking.ui.gui.views;

import com.fasterxml.jackson.databind.JsonNode;
import com.parking.modele.parking.Disponibilite;
import com.parking.modele.parking.TypePlace;
import com.parking.modele.utilisateur.TypeVehicule;
import com.parking.modele.utilisateur.Vehicule;
import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;
import com.parking.util.Conversion;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Détail d'une place et réservation (maquette p.6).
 * Données : GET /places/{id} (créneaux d'ouverture et créneaux déjà pris) et GET /moi/vehicules.
 * Réserver : POST /reservations (place bloquée, EN_ATTENTE) puis POST /reservations/{id}/paiement.
 * Invité : il choisit seulement un type de véhicule ; le paiement se fait après connexion (retour ici ensuite).
 */
public class PlaceDetailView extends JPanel implements Router.Rafraichissable {
    private static final String[] MODES = {"CARTE_BANCAIRE", "PAYPAL", "APPLE_PAY", "GOOGLE_PAY"};
    /** Types proposés à un invité (le dernier est le camion). */
    private static final String[] TYPES_INVITE = {"NORMALE", "THERMIQUE", "ELECTRIQUE", "CAMION"};

    /** Un véhicule du conducteur connecté. */
    private record MonVehicule(String immatriculation, String marque, String modele, String type) {
        String nom() {
            return marque + " " + modele;
        }
    }

    private final Consumer<Screen> navigate;
    private final JPanel conteneur = new JPanel(new BorderLayout());

    // Place affichée et créneau demandé
    private int idPlace;
    private String typePlace;
    private long tarifCentimes;
    private boolean reservable;
    private boolean ouverte;
    private boolean occupee;
    private boolean passe;
    private List<MonVehicule> vehicules = List.of();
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
        Integer id = GareoContext.getInstance().getPlaceChoisie();
        // le lien « ‹ page précédente » est ajouté au-dessus par la fenêtre (GareoMainFrame)
        Pile page = new Pile();
        if (id == null) {
            page.ajouter(EtatVide.carte("Aucune place choisie", "Choisis une place dans les résultats de recherche.", null));
        } else {
            try {
                JsonNode detail = GareoContext.getInstance().getApi().get("/places/" + id);
                vehicules = chargerVehicules();
                page.ajouter(colonnes(detail));
            } catch (ApiClient.ErreurApi e) {
                page.ajouter(EtatVide.erreur("Place indisponible", e.getMessage(), null));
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

    private JComponent colonnes(JsonNode detail) {
        JsonNode place = detail.path("place");
        JsonNode parking = place.path("parking");
        idPlace = place.path("id").asInt();
        typePlace = place.path("typePlace").asText();
        tarifCentimes = place.path("tarifHoraireCentimes").asLong();
        reservable = place.path("actif").asBoolean() && "VALIDEE".equals(place.path("statutValidation").asText());

        GareoContext.Recherche r = GareoContext.getInstance().getRecherche();
        LocalDateTime debut = r.debut();
        LocalDateTime fin = debut.plusHours(r.heures());

        List<Disponibilite> dispos = new ArrayList<>();
        for (JsonNode d : detail.path("disponibilites")) {
            dispos.add(new Disponibilite(d.path("id").asInt(), ApiClient.date(d.path("debut")), ApiClient.date(d.path("fin")),
                    d.path("recurrente").asBoolean(), null));
        }
        List<LocalDateTime[]> occupes = new ArrayList<>();
        occupee = false;
        for (JsonNode o : detail.path("creneauxOccupes")) {
            LocalDateTime od = ApiClient.date(o.path("debut"));
            LocalDateTime of = ApiClient.date(o.path("fin"));
            occupes.add(new LocalDateTime[]{od, of});
            occupee |= debut.isBefore(of) && fin.isAfter(od);
        }
        ouverte = Disponibilite.couvrent(dispos, debut, fin);
        passe = debut.isBefore(Conversion.maintenant().minusMinutes(15));

        JPanel colonnes = new JPanel(new BorderLayout(30, 0));
        colonnes.setOpaque(false);
        colonnes.add(partieGauche(parking, place.path("numero").asText(), dispos, occupes), BorderLayout.CENTER);
        JPanel droite = new JPanel(new BorderLayout());
        droite.setOpaque(false);
        droite.setBorder(new EmptyBorder(30, 0, 0, 0));
        droite.add(reservation(debut, fin, r.heures()), BorderLayout.NORTH);
        colonnes.add(droite, BorderLayout.EAST);
        majEtat();
        return colonnes;
    }

    // ---------- Colonne de gauche ----------

    private JComponent partieGauche(JsonNode parking, String numero, List<Disponibilite> dispos, List<LocalDateTime[]> occupes) {
        Pile p = new Pile();
        p.ajouter(UITheme.titreSection(parking.path("nom").asText() + " · place " + numero, 44));
        p.espace(6);
        p.ajouter(UITheme.texte(parking.path("adresse").asText(), 17, false, UITheme.TEXTE_DOUX));
        p.espace(20);
        p.ajouter(new Illustration("ELECTRIQUE".equals(typePlace)));
        p.espace(14);
        p.ajouter(UITheme.grille(4, 12, info("Type", Formats.typePlace(typePlace)), info("Tarif", Formats.tarif(tarifCentimes)),
                info("Ouverture", resumeOuverture(dispos)), info("Réservations à venir", String.valueOf(occupes.size()))));
        p.espace(12);
        p.ajouter(barreCompatibilite);
        p.espace(14);

        StringBuilder texte = new StringBuilder("<b>Ouverture :</b> ").append(detailOuverture(dispos)).append("<br><b>Déjà réservé :</b> ");
        if (occupes.isEmpty()) {
            texte.append("aucune réservation à venir");
        } else {
            List<String> creneaux = new ArrayList<>();
            for (int i = 0; i < Math.min(4, occupes.size()); i++) {
                creneaux.add(Formats.creneau(occupes.get(i)[0], occupes.get(i)[1]));
            }
            texte.append(String.join(" · ", creneaux)).append(occupes.size() > 4 ? "…" : "");
        }
        texte.append("<br><br>Le loueur te communique l'accès (code, badge ou clés) après le paiement.");
        Pile acces = new Pile();
        acces.ajouter(UITheme.titreSection("Horaires et accès", 20));
        acces.espace(10);
        acces.ajouter(UITheme.paragraphe(texte.toString(), 16, UITheme.TEXTE, 800));
        Carte c = new Carte(UITheme.BLANC).marge(20, 22);
        c.add(acces);
        p.ajouter(c);
        return p;
    }

    /** Durée totale des créneaux hebdomadaires, en heures. */
    private static long heuresParSemaine(List<Disponibilite> dispos) {
        long heures = 0;
        for (Disponibilite d : dispos) {
            if (d.isRecurrente()) {
                heures += Duration.between(d.getDateDebut(), d.getDateFin()).toHours();
            }
        }
        return heures;
    }

    private static String resumeOuverture(List<Disponibilite> dispos) {
        if (dispos.isEmpty()) {
            return "Fermée";
        }
        long heures = heuresParSemaine(dispos);
        return heures >= 7 * 24 ? "24 h/24" : heures > 0 ? heures + " h/sem." : "Ponctuelle";
    }

    private static String detailOuverture(List<Disponibilite> dispos) {
        if (dispos.isEmpty()) {
            return "aucun créneau pour le moment";
        }
        if (heuresParSemaine(dispos) >= 7 * 24) {
            return "tous les jours, 24 h/24";
        }
        List<String> textes = new ArrayList<>();
        for (Disponibilite d : dispos) {
            if (d.isRecurrente()) {
                boolean memeJour = d.getDateDebut().toLocalDate().equals(d.getDateFin().toLocalDate());
                textes.add("chaque " + jourSemaine(d.getDateDebut()) + " " + Formats.heure(d.getDateDebut()) + "–"
                        + (memeJour ? "" : jourSemaine(d.getDateFin()) + " ") + Formats.heure(d.getDateFin()));
            } else {
                textes.add(Formats.creneau(d.getDateDebut(), d.getDateFin()));
            }
        }
        return String.join(" · ", textes);
    }

    private static String jourSemaine(LocalDateTime d) {
        return d.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.FRANCE);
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
        long prix = tarifCentimes * heures;
        Pile p = new Pile();
        p.ajouter(UITheme.titreSection("Réserver cette place", 26));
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
            int i = Arrays.asList(TYPES_INVITE).indexOf(GareoContext.getInstance().getRecherche().typeVehicule());
            choixVehicule.setSelectedIndex(Math.max(0, i));
        } else if (vehicules.isEmpty()) {
            choixVehicule.setEnabled(false);
        } else {
            choixVehicule.setSelectedIndex(vehiculeConseille());
        }
        choixVehicule.addActionListener(e -> majEtat());
        p.ajouter(UITheme.champ(invite ? "Type de véhicule" : "Véhicule", true, choixVehicule));
        p.espace(16);
        JSeparator sep = new JSeparator();
        sep.setForeground(UITheme.LIGNE);
        p.ajouter(sep);
        p.espace(12);
        p.ajouter(new Ligne(8).ajouter(UITheme.texte(Formats.euros(tarifCentimes) + " × " + heures + " h", 15, false, UITheme.TEXTE_DOUX))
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
        note.ajouter(UITheme.paragraphe("La place est bloquée pour toi pendant le paiement (réservation « en attente »). "
                + "Si le paiement est refusé, elle est annulée et la place se libère.", 13.5f, UITheme.TEXTE_DOUX, 360));
        p.ajouter(note);

        Carte c = new Carte(UITheme.BLANC).marge(26, 24);
        c.add(p);
        c.largeur(470);
        return c;
    }

    /** Le véhicule par défaut s'il convient, sinon le premier véhicule compatible. */
    private int vehiculeConseille() {
        String parDefaut = GareoContext.getInstance().getVehiculeParDefaut();
        int premierCompatible = -1;
        for (int i = 0; i < vehicules.size(); i++) {
            if (compatible(vehicules.get(i))) {
                if (vehicules.get(i).immatriculation().equals(parDefaut)) {
                    return i;
                }
                if (premierCompatible < 0) {
                    premierCompatible = i;
                }
            }
        }
        return Math.max(0, premierCompatible);
    }

    private MonVehicule vehiculeChoisi() {
        int i = choixVehicule == null ? -1 : choixVehicule.getSelectedIndex();
        return i >= 0 && i < vehicules.size() ? vehicules.get(i) : null;
    }

    /** Même règle que le serveur : Vehicule.estCompatible (normale/thermique -> standard, électrique -> standard ou électrique...). */
    private boolean compatible(MonVehicule v) {
        return compatible(v.type());
    }

    private boolean compatible(String typeVehicule) {
        return Vehicule.typesCompatibles(TypeVehicule.valueOf(typeVehicule)).contains(TypePlace.valueOf(typePlace));
    }

    /** Type choisi par l'invité dans la liste. */
    private String typeInvite() {
        int i = choixVehicule == null ? 0 : Math.max(0, choixVehicule.getSelectedIndex());
        return TYPES_INVITE[i];
    }

    /** Message sous les informations (vert/rouge) et bouton de paiement, selon la place, le créneau et le véhicule. */
    private void majEtat() {
        long prix = tarifCentimes * GareoContext.getInstance().getRecherche().heures();
        MonVehicule v = vehiculeChoisi();
        if (!reservable) {
            bloquer("Cette place n'est pas proposée à la location pour le moment.", prix);
        } else if (passe) {
            bloquer("Ce créneau est déjà passé : modifie ta recherche.", prix);
        } else if (!ouverte) {
            bloquer("La place n'est pas ouverte sur tout ton créneau : regarde ses horaires ci-dessous.", prix);
        } else if (occupee) {
            bloquer("Cette place est déjà réservée sur ton créneau.", prix);
        } else if (GareoContext.getInstance().estInvite()) {
            String type = typeInvite();
            String sujet = "CAMION".equals(type) ? "un camion" : "une voiture " + VehiculesView.libelleType(type).toLowerCase();
            if (!compatible(type)) {
                bloquer("<b>" + Character.toUpperCase(sujet.charAt(0)) + sujet.substring(1) + "</b> ne peut pas occuper une place "
                        + Formats.typePlace(typePlace).toLowerCase() + ".", prix);
            } else {
                boolean recharge = "ELECTRIQUE".equals(typePlace) && "ELECTRIQUE".equals(type);
                barre(UITheme.NOIR, Icones.coche(18, UITheme.LIME),
                        "Compatible avec " + sujet.replaceFirst("^(un|une) ", "$1 <b>") + "</b>" + (recharge ? " : recharge disponible." : "."));
                bouton("Se connecter pour réserver · " + Formats.euros(prix), true, () -> seConnecter(false));
            }
        } else if (v == null) {
            barre(UITheme.NOIR, null, "Ajoute ton véhicule dans ton profil pour pouvoir réserver.");
            bouton("Ajouter un véhicule", true, () -> navigate.accept(Screen.PROFILE));
        } else if (!compatible(v)) {
            bloquer("Ta <b>" + v.nom() + "</b> (" + VehiculesView.libelleType(v.type()).toLowerCase()
                    + ") ne peut pas occuper une place " + Formats.typePlace(typePlace).toLowerCase() + ".", prix);
        } else {
            boolean recharge = "ELECTRIQUE".equals(typePlace) && "ELECTRIQUE".equals(v.type());
            barre(UITheme.NOIR, Icones.coche(18, UITheme.LIME),
                    "Compatible avec ta <b>" + v.nom() + "</b>" + (recharge ? " : recharge disponible." : "."));
            bouton("Réserver et payer " + Formats.euros(prix), true, () -> reserver(v));
        }
    }

    private void bloquer(String message, long prix) {
        barre(UITheme.ROUGE, null, message);
        bouton("Réserver et payer " + Formats.euros(prix), false, () -> { });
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

    // ---------- Actions ----------

    /** Ouvre la connexion (ou l'inscription) en revenant ensuite sur cette place. */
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

    /** Bloque la place (réservation EN_ATTENTE) puis la paie. */
    private void reserver(MonVehicule v) {
        ApiClient api = GareoContext.getInstance().getApi();
        GareoContext.Recherche r = GareoContext.getInstance().getRecherche();
        JsonNode reservation;
        try {
            reservation = api.post("/reservations", Map.of("placeId", idPlace, "immatriculation", v.immatriculation(),
                    "debut", ApiClient.iso(r.debut()), "dureeHeures", r.heures()));
        } catch (ApiClient.ErreurApi e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Réservation impossible", JOptionPane.WARNING_MESSAGE);
            rafraichir();
            return;
        }
        try {
            api.post("/reservations/" + reservation.path("id").asInt() + "/paiement", Map.of("modePaiement", MODES[modePaiement]));
            JOptionPane.showMessageDialog(this, "Paiement accepté : ta réservation est confirmée.", "Réservation",
                    JOptionPane.INFORMATION_MESSAGE);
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
