package com.parking.ui.gui.views;

import com.fasterxml.jackson.databind.JsonNode;
import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Espace loueur (maquette p.13) : revenus, graphique par mois et liste des places.
 * Données : GET /loueur/revenus et GET /loueur/places (rôle LOUEUR) ; PUT /loueur/places/{id} pour activer / désactiver.
 */
public class EspaceLoueurView extends JPanel implements Router.Rafraichissable {
    private static final int NB_MOIS = 6;

    private final Consumer<Screen> navigate;
    private final JPanel conteneur = new JPanel(new BorderLayout());

    public EspaceLoueurView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout());
        conteneur.setOpaque(false);
        add(Page.defilante(conteneur, UITheme.FOND, 30, 48), BorderLayout.CENTER);
    }

    /** Reconstruit l'écran (le menu de gauche affiche l'utilisateur connecté). */
    @Override
    public void rafraichir() {
        JPanel corps = new JPanel(new BorderLayout(28, 0));
        corps.setOpaque(false);
        JPanel menu = new JPanel(new BorderLayout());
        menu.setOpaque(false);
        menu.add(new MenuCompte(navigate, Screen.LOUEUR), BorderLayout.NORTH);
        corps.add(menu, BorderLayout.WEST);
        corps.add(contenu(), BorderLayout.CENTER);
        conteneur.removeAll();
        conteneur.add(corps);
        conteneur.revalidate();
        conteneur.repaint();
    }

    private JComponent contenu() {
        Pile p = new Pile();
        Ligne titre = new Ligne(10);
        titre.ajouter(UITheme.titrePage("Espace", "loueur"));
        titre.pousser();
        titre.ajouter(new Bouton("+ Ajouter une place", Bouton.Style.NOIR).marges(15, 24).taille(16.5f)
                .action(() -> navigate.accept(Screen.ADD_PLACE)));
        p.ajouter(titre);
        p.espace(20);

        if (!GareoContext.getInstance().estConnecte()) {
            p.ajouter(EtatVide.carte("Connecte-toi pour voir ton espace loueur",
                    "Tes places, leurs créneaux et tes revenus sont rattachés à ton compte.",
                    new Bouton("Se connecter", Bouton.Style.NOIR).marges(11, 20).action(() -> {
                        GareoContext.getInstance().setInscriptionDemandee(false);
                        GareoContext.getInstance().setEcranApresConnexion(Screen.LOUEUR);
                        navigate.accept(Screen.AUTH);
                    })));
            return p;
        }
        if (!estLoueur()) {
            p.ajouter(EtatVide.carte("Tu ne loues pas encore de place",
                    "Publie ta première place : fixe ton tarif et tes créneaux, un administrateur la vérifie, "
                            + "puis elle apparaît dans les recherches des conducteurs.",
                    new Bouton("Louer ma place", Bouton.Style.NOIR).marges(11, 20).action(() -> navigate.accept(Screen.ADD_PLACE))));
            return p;
        }

        JsonNode revenus;
        JsonNode places;
        try {
            revenus = GareoContext.getInstance().getApi().get("/loueur/revenus");
            places = GareoContext.getInstance().getApi().get("/loueur/places");
        } catch (ApiClient.ErreurApi e) {
            p.ajouter(EtatVide.erreur("Impossible de charger ton espace loueur", e.getMessage(),
                    new Bouton("Réessayer", Bouton.Style.NOIR).marges(11, 20).action(this::rafraichir)));
            return p;
        }

        int validees = 0;
        for (JsonNode pl : places) {
            if ("VALIDEE".equals(pl.path("place").path("statutValidation").asText())) {
                validees++;
            }
        }
        p.ajouter(UITheme.grille(4, 14,
                statistique("Revenus totaux", Formats.euros(revenus.path("totalCentimes").asLong()), true),
                statistique("Ce mois-ci", Formats.euros(revenus.path("ceMoisCentimes").asLong()), false),
                statistique("Réservations à venir", String.valueOf(revenus.path("reservationsAVenir").asInt()), false),
                statistique("Places validées", validees + " / " + places.size(), false)));
        p.espace(18);

        Pile graphique = new Pile();
        graphique.ajouter(UITheme.titreSection("Revenus par mois", 21));
        graphique.espace(14);
        graphique.ajouter(new Histogramme(derniersMois(revenus.path("parMois"))));
        Carte carteGraphique = new Carte(UITheme.BLANC).marge(24, 22, 18, 22);
        carteGraphique.add(graphique);
        p.ajouter(carteGraphique);
        p.espace(18);

        Tableau tableau = new Tableau("Mes places", new double[]{0.14, 0.32, 0.13, 0.12, 0.17, 0.12}, true,
                "Place", "Parking", "Type", "Tarif", "Statut", "");
        for (JsonNode pl : places) {
            JsonNode place = pl.path("place");
            tableau.ajouterLigne(Tableau.cellule(place.path("numero").asText(), true),
                    Tableau.cellule(place.path("parking").path("nom").asText(), false),
                    Tableau.cellule(Formats.typePlace(place.path("typePlace").asText()), false),
                    Tableau.cellule(Formats.tarif(place.path("tarifHoraireCentimes").asLong()), false),
                    statut(place), actionPlace(place));
        }
        if (places.isEmpty()) {
            tableau.ajouterMessage("Aucune place publiée pour l'instant.");
        }
        p.ajouter(tableau);
        return p;
    }

    private static boolean estLoueur() {
        String role = GareoContext.getInstance().getUtilisateur().getRole();
        return "LOUEUR".equals(role) || "ADMIN".equals(role);
    }

    private static Etiquette statut(JsonNode place) {
        switch (place.path("statutValidation").asText()) {
            case "VALIDEE":
                return place.path("actif").asBoolean()
                        ? new Etiquette("Active", Etiquette.Style.LIME) : new Etiquette("Désactivée", Etiquette.Style.GRIS);
            case "REFUSEE":
                return new Etiquette("Refusée", Etiquette.Style.NOIR);
            default:
                return new Etiquette("En vérification", Etiquette.Style.CONTOUR);
        }
    }

    /** « Désactiver » / « Activer » : la place sort (ou revient) dans les recherches. */
    private JComponent actionPlace(JsonNode place) {
        if (!"VALIDEE".equals(place.path("statutValidation").asText())) {
            return new JLabel();
        }
        boolean actif = place.path("actif").asBoolean();
        return UITheme.lien(actif ? "Désactiver" : "Activer", 15, UITheme.TEXTE, () -> {
            Map<String, Object> corps = new HashMap<>();
            corps.put("numero", place.path("numero").asText());
            corps.put("typePlace", place.path("typePlace").asText());
            corps.put("tarifHoraireCentimes", place.path("tarifHoraireCentimes").asLong());
            corps.put("actif", !actif);
            try {
                GareoContext.getInstance().getApi().put("/loueur/places/" + place.path("id").asInt(), corps);
            } catch (ApiClient.ErreurApi e) {
                JOptionPane.showMessageDialog(this, e.getMessage(), "Modifier la place", JOptionPane.WARNING_MESSAGE);
            }
            rafraichir();
        });
    }

    /** Les NB_MOIS derniers mois (le mois en cours en dernier), en centimes. */
    private static Map<YearMonth, Long> derniersMois(JsonNode parMois) {
        Map<String, Long> recus = new HashMap<>();
        for (JsonNode m : parMois) {
            recus.put(m.path("mois").asText(), m.path("montantCentimes").asLong());
        }
        Map<YearMonth, Long> res = new LinkedHashMap<>();
        YearMonth courant = YearMonth.now();
        for (int i = NB_MOIS - 1; i >= 0; i--) {
            YearMonth m = courant.minusMonths(i);
            res.put(m, recus.getOrDefault(m.toString(), 0L));
        }
        return res;
    }

    /** Carte de chiffre clé ; la première est noire avec un grand chiffre fin. */
    static JComponent statistique(String libelle, String valeur, boolean sombre) {
        Pile p = new Pile();
        p.ajouter(UITheme.texte(libelle, 14.5f, false, sombre ? UITheme.TEXTE_SUR_NOIR : UITheme.TEXTE_DOUX));
        p.espace(8);
        JLabel v = new JLabel(valeur);
        v.setFont(sombre ? UITheme.titre(46, false) : UITheme.titre(34, true));
        v.setForeground(sombre ? Color.WHITE : UITheme.TEXTE);
        p.ajouter(v);
        Carte c = new Carte(sombre ? UITheme.NOIR : UITheme.BLANC).marge(20, 20, 22, 20);
        c.add(p);
        return c;
    }

    /** Histogramme des revenus : barres grises, le mois en cours en noir, montant au-dessus de chaque barre. */
    private static class Histogramme extends JComponent {
        private final String[] mois;
        private final long[] montants;

        Histogramme(Map<YearMonth, Long> donnees) {
            mois = new String[donnees.size()];
            montants = new long[donnees.size()];
            int i = 0;
            for (Map.Entry<YearMonth, Long> e : donnees.entrySet()) {
                mois[i] = e.getKey().getMonth().getDisplayName(TextStyle.SHORT, Locale.FRANCE);
                montants[i++] = e.getValue();
            }
            setPreferredSize(new Dimension(600, 230));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = UITheme.lisse(g0);
            int n = mois.length;
            int ecart = 18;
            int largeur = (getWidth() - ecart * (n - 1)) / n;
            int haut = 24;
            int hauteurMax = getHeight() - 34 - haut;
            long max = 1;
            for (long v : montants) {
                max = Math.max(max, v);
            }
            if (java.util.Arrays.stream(montants).allMatch(v -> v == 0)) {
                String note = "Pas encore de revenus : ils s'afficheront ici après tes premières réservations payées.";
                g.setFont(UITheme.texte(15, false));
                g.setColor(UITheme.TEXTE_DOUX);
                g.drawString(note, (getWidth() - g.getFontMetrics().stringWidth(note)) / 2, haut + hauteurMax / 2);
            }
            for (int i = 0; i < n; i++) {
                boolean courant = i == n - 1;
                int h = Math.max(6, (int) (hauteurMax * montants[i] / max));
                int x = i * (largeur + ecart);
                int y = haut + hauteurMax - h;
                g.setColor(courant ? UITheme.NOIR : UITheme.GRIS_BARRE);
                g.fillRoundRect(x, y, largeur, h, 14, 14);
                g.setFont(UITheme.texte(13, true));
                FontMetrics fm = g.getFontMetrics();
                if (montants[i] > 0) {
                    String montant = Formats.euros(montants[i]);
                    g.setColor(UITheme.TEXTE);
                    g.drawString(montant, x + (largeur - fm.stringWidth(montant)) / 2, y - 7);
                }
                g.setColor(courant ? UITheme.TEXTE : UITheme.TEXTE_DOUX);
                g.setFont(UITheme.texte(14, courant));
                fm = g.getFontMetrics();
                g.drawString(mois[i], x + (largeur - fm.stringWidth(mois[i])) / 2, getHeight() - 6);
            }
            g.dispose();
        }
    }
}
