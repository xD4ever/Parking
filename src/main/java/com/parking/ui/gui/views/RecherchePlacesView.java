package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.List;
import java.util.function.Consumer;

/** Résultats de recherche (maquette p.5) : critères en haut, liste des places à gauche, carte à droite. */
public class RecherchePlacesView extends JPanel implements Router.Rafraichissable {

    /** Place affichée : position sur la carte en fraction de la largeur/hauteur (x, y). */
    record Resultat(String nom, String details, boolean electrique, long tarifCentimes, double x, double y) {
    }

    /** Données de démonstration (les mêmes que la maquette). */
    static final List<Resultat> PLACES = List.of(
            new Resultat("Parking Gare · B14", "Électrique · recharge dispo · 350 m", true, 250, 0.62, 0.38),
            new Resultat("Garage rue Lomprez · Place 3", "Standard · particulier · 500 m", false, 180, 0.22, 0.28),
            new Resultat("Parking Centre · C02", "Standard · public · 700 m", false, 200, 0.80, 0.60),
            new Resultat("Hôtel de ville · niveau -1", "Électrique · public · 900 m", true, 240, 0.34, 0.78));

    private final Consumer<Screen> navigate;
    private final Ligne criteres = new Ligne(10);
    private final Pile liste = new Pile();
    private final Carte carte = new CartePlan();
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
        rafraichir();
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
        construireListe();
    }

    private static Bouton critere(String texte, Bouton.Style style, Icones.Icone icone) {
        Bouton b = new Bouton(texte, style).marges(12, 20).taille(15.5f);
        if (icone != null) {
            b.icone(icone);
        }
        return b;
    }

    private void construireListe() {
        GareoContext.Recherche r = GareoContext.getInstance().getRecherche();
        liste.removeAll();
        Ligne entete = new Ligne(10);
        entete.ajouter(UITheme.titreSection(PLACES.size() + " places libres", 29));
        entete.pousser();
        entete.ajouter(UITheme.texte("Triées par distance", 14.5f, false, UITheme.TEXTE_DOUX));
        liste.ajouter(entete);
        liste.espace(14);
        for (int i = 0; i < PLACES.size(); i++) {
            liste.ajouter(carteResultat(PLACES.get(i), i, r.heures()));
            liste.espace(12);
        }
        liste.revalidate();
        liste.repaint();
        carte.repaint();
    }

    /** Une place dans la liste : noire avec bord lime si elle est sélectionnée. */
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
        JLabel total = UITheme.texte(Formats.euros(p.tarifCentimes() * heures), 20, true, texte);
        total.setFont(UITheme.titre(20, true));
        prix.ajouterDroite(total);
        prix.ajouterDroite(UITheme.texte(Formats.euros(p.tarifCentimes()) + "/h", 13.5f, false,
                choisie ? UITheme.TEXTE_SUR_NOIR : UITheme.TEXTE_DOUX));
        l.ajouter(prix);

        Carte c = new Carte(choisie ? UITheme.NOIR : UITheme.BLANC).rayon(24).marge(18, 18);
        if (choisie) {
            c.bord(UITheme.LIME, 2f);
        }
        c.add(l);
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                choisir(index);
            }
        });
        return c;
    }

    /** Premier clic : sélectionne la place ; second clic : ouvre son détail. */
    private void choisir(int index) {
        if (index == selection) {
            navigate.accept(Screen.DETAIL);
            return;
        }
        selection = index;
        construireListe();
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
                    for (int i = 0; i < PLACES.size(); i++) {
                        Point p = position(PLACES.get(i));
                        if (Math.abs(e.getX() - p.x) < 45 && Math.abs(e.getY() - p.y) < 22) {
                            choisir(i);
                            return;
                        }
                    }
                }
            });
        }

        private Point position(Resultat r) {
            return new Point((int) (r.x() * getWidth()), (int) (r.y() * getHeight()));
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
            Point moi = new Point((int) (w * 0.47), (int) (h * 0.67));
            Point cible = position(PLACES.get(selection));
            g.setColor(UITheme.LIME);
            g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]{7, 9}, 0));
            g.draw(new Line2D.Double(moi.x, moi.y, cible.x, cible.y + 24));
            g.setColor(new Color(220, 242, 71, 45));
            g.fill(new Ellipse2D.Double(moi.x - 40, moi.y - 40, 80, 80));
            g.setColor(UITheme.LIME);
            g.fill(new Ellipse2D.Double(moi.x - 12, moi.y - 12, 24, 24));
            g.setColor(UITheme.NOIR);
            g.setStroke(new BasicStroke(2));
            g.draw(new Ellipse2D.Double(moi.x - 12, moi.y - 12, 24, 24));

            // étiquettes de prix
            for (int i = 0; i < PLACES.size(); i++) {
                Point p = position(PLACES.get(i));
                etiquette(g, p, Formats.euros(PLACES.get(i).tarifCentimes()), i == selection ? UITheme.LIME : Color.WHITE, UITheme.NOIR);
            }
            etiquette(g, new Point((int) (w * 0.14), (int) (h * 0.58)), "Complet", new Color(0x2E2F2B), new Color(0xB9BAB4));

            // zoom + / −
            bouton(g, w - 42, 42, true);
            bouton(g, w - 42, 100, false);

            // légende
            int ly = h - 54;
            g.setColor(new Color(0x1A1A19));
            g.fillRoundRect(18, ly, 296, 38, 16, 16);
            g.setColor(UITheme.SOMBRE_BORD);
            g.setStroke(new BasicStroke(1));
            g.drawRoundRect(18, ly, 296, 38, 16, 16);
            g.setFont(UITheme.texte(13.5f, false));
            int x = 34;
            x = legende(g, x, ly + 19, UITheme.LIME, "Sélectionnée");
            x = legende(g, x, ly + 19, Color.WHITE, "Libre");
            legende(g, x, ly + 19, new Color(0x6B6C67), "Complet");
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
