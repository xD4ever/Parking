package com.parking.ui.gui.views;

import com.fasterxml.jackson.databind.JsonNode;
import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Résultats de recherche (maquette p.5) : critères en haut, liste des parkings à gauche, carte à droite.
 * Les parkings viennent de l'API : GET /parkings/recherche (au moins une place libre, validée et compatible avec le
 * véhicule). Le prix affiché est celui de la place attribuée en réservant dans ce parking.
 */
public class RecherchePlacesView extends JPanel implements Router.Rafraichissable {

    /** Un parking renvoyé par l'API (id = id du parking). */
    record Resultat(int id, String nom, String details, boolean electrique, long tarifCentimes, long prixTotalCentimes,
                    double latitude, double longitude, int placesLibres) {
    }

    /** Positions de repli sur la carte quand les parkings n'ont pas de coordonnées distinctes. */
    private static final double[][] POSITIONS_REPLI = {
            {0.62, 0.38}, {0.22, 0.28}, {0.80, 0.60}, {0.34, 0.78}, {0.50, 0.18}, {0.86, 0.26}, {0.16, 0.55}, {0.66, 0.84}};

    private final Consumer<Screen> navigate;
    private final Ligne criteres = new Ligne(10);
    private final Pile liste = new Pile();
    private final CartePlan carte = new CartePlan();
    private List<Resultat> resultats = List.of();
    private String remarque;
    private String erreur;
    private int selection = 0;

    public RecherchePlacesView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout());
        setBackground(UITheme.FOND);

        // Bandeau blanc des critères
        JPanel barre = new JPanel(new BorderLayout());
        barre.setOpaque(false);
        barre.add(criteres, BorderLayout.CENTER);
        barre.add(new Bouton("Modifier la recherche", Bouton.Style.NOIR).marges(12, 22).taille(15.5f)
                .action(() -> navigate.accept(Screen.HOME)), BorderLayout.EAST);
        add(new Page.Bande(barre, UITheme.BLANC, 14, 14), BorderLayout.NORTH);

        // Liste + carte
        JPanel corps = new JPanel(new BorderLayout(24, 0));
        corps.setOpaque(false);
        JScrollPane defile = Page.pleineLargeur(liste, UITheme.FOND);
        defile.setPreferredSize(new Dimension(420, 10));
        corps.add(defile, BorderLayout.WEST);
        corps.add(carte, BorderLayout.CENTER);
        add(new Page.Bande(corps, UITheme.FOND, 22, 24), BorderLayout.CENTER);
    }

    @Override
    public void rafraichir() {
        GareoContext.Recherche r = GareoContext.getInstance().getRecherche();
        criteres.removeAll();
        criteres.ajouter(critere(r.destination(), Bouton.Style.GRIS, Icones.epingle(17, UITheme.TEXTE)));
        criteres.ajouter(critere(Formats.creneau(r.debut(), r.heures()), Bouton.Style.GRIS, null));
        criteres.ajouter(critere(VehiculesView.libelleType(r.typeVehicule()), Bouton.Style.LIME,
                "ELECTRIQUE".equals(r.typeVehicule()) ? Icones.eclair(16, UITheme.NOIR) : Icones.voiture(16, UITheme.NOIR)));
        criteres.ajouter(critere("Type : compatibles", Bouton.Style.CONTOUR_CLAIR, null));
        criteres.revalidate();
        charger(r);
        selection = 0;
        construireListe();
    }

    private static Bouton critere(String texte, Bouton.Style style, Icones.Icone icone) {
        Bouton b = new Bouton(texte, style).marges(12, 20).taille(15.5f);
        if (icone != null) {
            b.icone(icone);
        }
        return b;
    }

    // ---------- Données ----------

    /** Cherche d'abord autour de la destination ; si rien n'y est libre, propose les autres places. */
    private void charger(GareoContext.Recherche r) {
        erreur = null;
        remarque = null;
        String destination = r.destination() == null ? "" : r.destination().trim();
        boolean partout = destination.isEmpty() || destination.equalsIgnoreCase("Autour de moi");
        try {
            resultats = chercher(r, partout ? null : destination);
            if (resultats.isEmpty() && !partout) {
                resultats = chercher(r, null);
                if (!resultats.isEmpty()) {
                    remarque = "Rien de libre à « " + destination + " » sur ce créneau : voici les autres parkings.";
                }
            }
        } catch (ApiClient.ErreurApi e) {
            resultats = List.of();
            erreur = e.getMessage();
        }
    }

    private List<Resultat> chercher(GareoContext.Recherche r, String zone) {
        StringBuilder url = new StringBuilder("/parkings/recherche?taille=100")
                .append("&debut=").append(ApiClient.enc(ApiClient.iso(r.debut())))
                .append("&dureeHeures=").append(r.heures())
                .append("&typeVehicule=").append(r.typeVehicule());
        if (zone != null) {
            url.append("&zone=").append(ApiClient.enc(zone));
        }
        List<Resultat> res = new ArrayList<>();
        for (JsonNode e : GareoContext.getInstance().getApi().get(url.toString()).path("elements")) {
            JsonNode parking = e.path("parking");
            int libres = e.path("placesLibres").asInt();
            boolean recharge = e.path("rechargeDisponible").asBoolean();
            String details = libres + (libres > 1 ? " places libres" : " place libre")
                    + (recharge ? " · recharge dispo" : "") + " · " + parking.path("adresse").asText();
            res.add(new Resultat(parking.path("id").asInt(), parking.path("nom").asText(), details, recharge,
                    e.path("tarifHoraireCentimes").asLong(), e.path("prixTotalCentimes").asLong(),
                    parking.path("latitude").asDouble(), parking.path("longitude").asDouble(), libres));
        }
        return res;
    }

    // ---------- Liste ----------

    private void construireListe() {
        liste.removeAll();
        Ligne entete = new Ligne(10);
        int n = resultats.size();
        entete.ajouter(UITheme.titreSection(n + (n > 1 ? " parkings" : " parking"), 29));
        entete.pousser();
        if (n > 1) {
            entete.ajouter(UITheme.texte("Triées par prix", 14.5f, false, UITheme.TEXTE_DOUX));
        }
        liste.ajouter(entete);
        liste.espace(14);
        if (erreur != null) {
            liste.ajouter(EtatVide.erreur("Recherche impossible", erreur,
                    new Bouton("Réessayer", Bouton.Style.NOIR).marges(11, 20).action(this::rafraichir)));
        } else if (n == 0) {
            liste.ajouter(EtatVide.carte("Aucun parking disponible",
                    "Aucun parking n'a de place libre pour ton véhicule sur ce créneau. Essaie un autre horaire ou une durée plus courte.",
                    new Bouton("Modifier la recherche", Bouton.Style.NOIR).marges(11, 20).action(() -> navigate.accept(Screen.HOME))));
        }
        if (remarque != null) {
            liste.ajouter(UITheme.paragraphe(remarque, 14.5f, UITheme.TEXTE_DOUX, 400));
            liste.espace(12);
        }
        int heures = GareoContext.getInstance().getRecherche().heures();
        for (int i = 0; i < n; i++) {
            liste.ajouter(carteResultat(resultats.get(i), i, heures));
            liste.espace(12);
        }
        liste.revalidate();
        liste.repaint();
        carte.repaint();
    }

    /** Un parking dans la liste : noir avec bord lime s'il est sélectionné. */
    private JComponent carteResultat(Resultat p, int index, int heures) {
        boolean choisie = index == selection;
        Color texte = choisie ? Color.WHITE : UITheme.TEXTE;
        Icon icone = p.electrique() ? Icones.eclair(26, UITheme.NOIR) : Icones.voiture(26, new Color(0x55564F));

        Ligne l = new Ligne(16);
        l.ajouter(UITheme.pastille(icone, 70, choisie ? UITheme.LIME : UITheme.GRIS_TAG, 16));
        Pile noms = new Pile();
        noms.ajouter(UITheme.paragraphe("<b>" + p.nom() + "</b>", 17, texte, 190));
        noms.espace(3);
        noms.ajouter(UITheme.paragraphe(p.details(), 14, choisie ? UITheme.TEXTE_SUR_NOIR : UITheme.TEXTE_DOUX, 190));
        l.ajouterEtire(noms);
        Pile prix = new Pile();
        JLabel total = UITheme.texte(Formats.euros(p.prixTotalCentimes()), 20, true, texte);
        total.setFont(UITheme.titre(20, true));
        prix.ajouterDroite(total);
        prix.ajouterDroite(UITheme.texte(Formats.tarif(p.tarifCentimes()) + " · " + heures + " h", 13.5f, false,
                choisie ? UITheme.TEXTE_SUR_NOIR : UITheme.TEXTE_DOUX));
        l.ajouter(prix);

        Pile contenu = new Pile();
        contenu.ajouter(l);
        if (choisie) {
            contenu.espace(14);
            contenu.ajouterDroite(new Bouton("Voir et réserver", Bouton.Style.LIME).marges(10, 18).taille(15)
                    .action(() -> ouvrir(index)));
        }
        Carte c = new Carte(choisie ? UITheme.NOIR : UITheme.BLANC).rayon(24).marge(18, 18);
        if (choisie) {
            c.bord(UITheme.LIME, 2f);
        }
        c.add(contenu);
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                choisir(index);
            }
        });
        return c;
    }

    /** Premier clic : sélectionne le parking ; second clic : ouvre son détail. */
    private void choisir(int index) {
        if (index == selection) {
            ouvrir(index);
            return;
        }
        selection = index;
        construireListe();
    }

    private void ouvrir(int index) {
        GareoContext.getInstance().setParkingChoisi(resultats.get(index).id());
        navigate.accept(Screen.DETAIL);
    }

    // ---------- Carte (plan stylisé) ----------

    private class CartePlan extends Carte {
        CartePlan() {
            super(UITheme.NOIR);
            rayon(32);
            setLayout(null);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    Point2D.Double[] positions = positions();
                    for (int i = 0; i < positions.length; i++) {
                        Point p = pixel(positions[i]);
                        if (Math.abs(e.getX() - p.x) < 45 && Math.abs(e.getY() - p.y) < 22) {
                            choisir(i);
                            return;
                        }
                    }
                }
            });
        }

        /**
         * Position de chaque parking en fraction de la carte (x, y), d'après sa latitude et sa longitude.
         * Les étiquettes qui se chevauchent sont légèrement décalées.
         */
        private Point2D.Double[] positions() {
            int n = resultats.size();
            Point2D.Double[] pos = new Point2D.Double[n];
            double minLat = Double.MAX_VALUE, maxLat = -Double.MAX_VALUE, minLng = Double.MAX_VALUE, maxLng = -Double.MAX_VALUE;
            for (Resultat r : resultats) {
                minLat = Math.min(minLat, r.latitude());
                maxLat = Math.max(maxLat, r.latitude());
                minLng = Math.min(minLng, r.longitude());
                maxLng = Math.max(maxLng, r.longitude());
            }
            boolean etalee = n > 1 && (maxLat - minLat > 1e-4 || maxLng - minLng > 1e-4);
            for (int i = 0; i < n; i++) {
                Resultat r = resultats.get(i);
                if (etalee) {
                    double x = maxLng - minLng < 1e-9 ? 0.5 : (r.longitude() - minLng) / (maxLng - minLng);
                    double y = maxLat - minLat < 1e-9 ? 0.5 : (maxLat - r.latitude()) / (maxLat - minLat);
                    pos[i] = new Point2D.Double(0.14 + 0.66 * x, 0.14 + 0.62 * y);
                } else {
                    double[] p = POSITIONS_REPLI[i % POSITIONS_REPLI.length];
                    pos[i] = new Point2D.Double(p[0], p[1]);
                }
                for (int j = 0; j < i; j++) {
                    if (Math.abs(pos[i].x - pos[j].x) < 0.12 && Math.abs(pos[i].y - pos[j].y) < 0.07) {
                        pos[i].y = pos[j].y + 0.09;
                        j = -1; // revérifie avec toutes les étiquettes déjà placées
                    }
                }
            }
            return pos;
        }

        private Point pixel(Point2D.Double fraction) {
            return new Point((int) (fraction.x * getWidth()), (int) (fraction.y * getHeight()));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = UITheme.lisse(g0);
            int w = getWidth();
            int h = getHeight();
            g.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, 32, 32));

            // routes
            g.setColor(UITheme.SOMBRE_CARTE_2);
            g.setStroke(new BasicStroke(22));
            g.draw(new Line2D.Double(w * 0.10, 0, w * 0.18, h));
            g.draw(new Line2D.Double(w * 0.33, 0, w * 0.41, h));
            g.draw(new Line2D.Double(w * 0.78, 0, w * 0.72, h));
            g.draw(new Line2D.Double(0, h * 0.25, w, h * 0.30));
            g.draw(new Line2D.Double(0, h * 0.47, w, h * 0.55));
            g.draw(new Line2D.Double(0, h * 0.83, w, h * 0.74));
            g.setStroke(new BasicStroke(14));
            g.draw(new Line2D.Double(w * 0.52, h * 0.18, w * 0.88, h * 0.95));
            g.draw(new Line2D.Double(0, h * 0.65, w * 0.32, h * 0.64));
            g.draw(new Line2D.Double(w * 0.88, h * 0.08, w, h * 0.16));

            // position du conducteur et trajet vers la place choisie
            Point2D.Double[] positions = positions();
            Point moi = new Point((int) (w * 0.47), (int) (h * 0.67));
            if (positions.length > 0) {
                Point cible = pixel(positions[Math.min(selection, positions.length - 1)]);
                g.setColor(UITheme.LIME);
                g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]{7, 9}, 0));
                g.draw(new Line2D.Double(moi.x, moi.y, cible.x, cible.y + 24));
            }
            g.setColor(new Color(220, 242, 71, 45));
            g.fill(new Ellipse2D.Double(moi.x - 40, moi.y - 40, 80, 80));
            g.setColor(UITheme.LIME);
            g.fill(new Ellipse2D.Double(moi.x - 12, moi.y - 12, 24, 24));
            g.setColor(UITheme.NOIR);
            g.setStroke(new BasicStroke(2));
            g.draw(new Ellipse2D.Double(moi.x - 12, moi.y - 12, 24, 24));

            // étiquettes de prix (la place choisie est dessinée en dernier, au-dessus des autres)
            for (int i = 0; i < positions.length; i++) {
                if (i != selection) {
                    etiquette(g, pixel(positions[i]), Formats.euros(resultats.get(i).tarifCentimes()), Color.WHITE, UITheme.NOIR);
                }
            }
            if (selection < positions.length) {
                etiquette(g, pixel(positions[selection]), Formats.euros(resultats.get(selection).tarifCentimes()), UITheme.LIME, UITheme.NOIR);
            }

            // zoom + / −
            bouton(g, w - 42, 42, true);
            bouton(g, w - 42, 100, false);

            // légende
            int ly = h - 54;
            g.setColor(new Color(0x1A1A19));
            g.fillRoundRect(18, ly, 206, 38, 16, 16);
            g.setColor(UITheme.SOMBRE_BORD);
            g.setStroke(new BasicStroke(1));
            g.drawRoundRect(18, ly, 206, 38, 16, 16);
            g.setFont(UITheme.texte(13.5f, false));
            int x = 34;
            x = legende(g, x, ly + 19, UITheme.LIME, "Sélectionnée");
            legende(g, x, ly + 19, Color.WHITE, "Libre");
            g.dispose();
        }

        private void etiquette(Graphics2D g, Point centre, String texte, Color fond, Color couleur) {
            g.setFont(UITheme.texte(15.5f, true));
            FontMetrics fm = g.getFontMetrics();
            int lw = fm.stringWidth(texte) + 28;
            int lh = 38;
            if (fond.equals(UITheme.LIME)) {
                g.setColor(new Color(220, 242, 71, 60));
                g.fillRoundRect(centre.x - lw / 2 - 6, centre.y - lh / 2 - 6, lw + 12, lh + 12, 20, 20);
            }
            g.setColor(fond);
            g.fillRoundRect(centre.x - lw / 2, centre.y - lh / 2, lw, lh, 14, 14);
            g.setColor(couleur);
            g.drawString(texte, centre.x - fm.stringWidth(texte) / 2, centre.y + (fm.getAscent() - fm.getDescent()) / 2);
        }

        private void bouton(Graphics2D g, int cx, int cy, boolean plus) {
            g.setColor(new Color(0x1A1A19));
            g.fillOval(cx - 22, cy - 22, 44, 44);
            g.setColor(UITheme.SOMBRE_BORD);
            g.setStroke(new BasicStroke(1));
            g.drawOval(cx - 22, cy - 22, 44, 44);
            Icon i = plus ? Icones.plus(18, Color.WHITE) : Icones.moins(18, Color.WHITE);
            i.paintIcon(this, g, cx - 9, cy - 9);
        }

        private int legende(Graphics2D g, int x, int y, Color point, String texte) {
            g.setColor(point);
            g.fillOval(x, y - 5, 10, 10);
            g.setColor(new Color(0xDADAD5));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(texte, x + 16, y + (fm.getAscent() - fm.getDescent()) / 2);
            return x + 16 + fm.stringWidth(texte) + 18;
        }
    }
}
