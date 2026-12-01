package com.parking.ui.gui.views;

import com.parking.ui.gui.Icones;
import com.parking.ui.gui.UITheme;

import javax.swing.*;
import javax.swing.event.ChangeListener;
import java.awt.*;
import java.awt.geom.*;

/**
 * Scène animée de l'accueil : vue du dessus d'un trajet qui traverse quatre types de parkings
 * (souterrain, hôtel, stade, chez un particulier). La voiture avance quand on fait défiler la page :
 * elle reste au milieu de l'écran et finit par se garer sur « TA PLACE ».
 * À droite, le texte de la zone traversée s'allume.
 */
public class SceneParcours extends JComponent {
    private static final int HAUTEUR = 2300;
    private static final int MARGE_HAUT = 70;
    private static final int LARGEUR_VOIE = 104;

    private static final Color FOND_CARTE = new Color(0x141513);
    private static final Color ROUTE = new Color(0x1F201C);
    private static final Color TRAIT = new Color(255, 255, 255, 45);
    private static final Color BATIMENT = new Color(0x22231F);
    private static final Color GRIS_TEXTE = new Color(0xB9BAB4);

    /** Les quatre zones du trajet : étiquette, titre (2 parties), description, mots-clés, prix. */
    private static final String[][] ZONES = {
            {"P3 · Parking souterrain", "Les parkings publics,", "sans tourner en rond.",
                    "Garéo te montre les places libres des parkings publics et privés autour de ta destination, "
                            + "au bon tarif et compatibles avec ton véhicule.",
                    "24 h/24|Recharge électrique|Lecture de plaque", "dès 2,00 €/h"},
            {"Hôtel", "Les places d'hôtel,", "libres en journée.",
                    "Quand les clients sont partis, les hôtels ouvrent leur parking aux conducteurs. "
                            + "Toi, tu te gares au cœur de la ville.",
                    "Centre-ville|Places surveillées|À l'heure", "dès 1,80 €/h"},
            {"Stade", "Les soirs de match,", "ta place t'attend.",
                    "Stades et salles de concert ouvrent leurs parkings aux supporters : "
                            + "réserve avant de partir, gare-toi sans stress.",
                    "Mode événement|Prix fixe|Accès rapide", "8 € la soirée"},
            {"Chez un particulier", "La place d'un voisin,", "juste pour toi.",
                    "Des particuliers louent leur allée ou leur garage quand ils ne s'en servent pas. "
                            + "Toi aussi, fais travailler ta place.",
                    "Le plus proche|Le moins cher|Revenus pour le loueur", "dès 1,20 €/h"}};

    /**
     * Photo de chaque zone : la première trouvée dans src/gareo-assets/ est utilisée.
     * Pour changer une photo, il suffit de déposer le fichier (ex : photos/hotel.jpg).
     */
    private static final String[][] PHOTOS = {
            {"photos/souterrain.jpg", "photos/garage-cars.jpg"},
            {"photos/hotel.jpg", "photos/garage-empty-teal.jpg"},
            {"photos/stade.jpg", "as-designed/event-banner.jpg"},
            {"photos/particulier.jpg", "as-designed/home-hero.jpg"}};
    private final Image[] photos = new Image[ZONES.length];

    // état de l'animation
    private double centreVue = 0;       // milieu de la fenêtre, en coordonnées de la scène
    private double vitesse = 0;          // vitesse de défilement (traînées derrière la voiture)
    private double phase = 0;            // pulsation des lumières
    private final double[] eclat = new double[ZONES.length]; // 0 = texte éteint, 1 = allumé

    private JViewport vue;
    private final ChangeListener ecouteDefilement = e -> majPosition();
    private final Timer animation = new Timer(30, e -> animer());

    public SceneParcours() {
        setPreferredSize(new Dimension(900, HAUTEUR));
        setOpaque(false);
    }

    // ---------- Suivi du défilement ----------

    /** Charge la photo de chaque zone (la première disponible de la liste). */
    private void chargerPhotos() {
        for (int i = 0; i < PHOTOS.length; i++) {
            photos[i] = null;
            for (String chemin : PHOTOS[i]) {
                Image img = UITheme.image(chemin);
                if (img != null && img.getWidth(null) > 0) {
                    photos[i] = img;
                    break;
                }
            }
        }
    }

    @Override
    public void addNotify() {
        super.addNotify();
        chargerPhotos();
        vue = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, this);
        if (vue != null) {
            vue.addChangeListener(ecouteDefilement);
        }
        animation.start();
        majPosition();
    }

    @Override
    public void removeNotify() {
        if (vue != null) {
            vue.removeChangeListener(ecouteDefilement);
        }
        animation.stop();
        super.removeNotify();
    }

    /** Recalcule où se trouve le milieu de la fenêtre dans la scène. */
    private void majPosition() {
        if (vue == null || !isShowing()) {
            return;
        }
        Point haut = SwingUtilities.convertPoint(this, 0, 0, vue);
        double nouveau = vue.getHeight() / 2.0 - haut.y;
        vitesse = Math.min(60, vitesse + Math.abs(nouveau - centreVue) * 0.5);
        centreVue = nouveau;
        repaint();
    }

    private void animer() {
        if (!isShowing()) {
            return;
        }
        phase += 0.08;
        vitesse *= 0.86;
        int active = zoneDe(positionVoiture().getY());
        for (int i = 0; i < eclat.length; i++) {
            double cible = i == active ? 1 : 0;
            eclat[i] += (cible - eclat[i]) * 0.18;
        }
        repaint();
    }

    // ---------- Géométrie ----------

    private double largeurCarte() {
        return getWidth() * 0.54;
    }

    private double voieX() {
        return largeurCarte() * 0.5;
    }

    private double hauteurZone() {
        return (HAUTEUR - MARGE_HAUT - 60) / (double) ZONES.length;
    }

    private double hautZone(int i) {
        return MARGE_HAUT + i * hauteurZone();
    }

    private int zoneDe(double y) {
        return (int) Math.max(0, Math.min(ZONES.length - 1, (y - MARGE_HAUT) / hauteurZone()));
    }

    /** Place « TA PLACE » (zone 4, à gauche de la voie). */
    private Rectangle2D placeCible() {
        double y = hautZone(3) + hauteurZone() * 0.62;
        double x = voieX() - LARGEUR_VOIE / 2.0 - 170;
        return new Rectangle2D.Double(x, y - 55, 170, 110);
    }

    /** Position de la voiture : elle suit le milieu de l'écran, puis tourne dans sa place. */
    private Point2D positionVoiture() {
        return trajet()[0];
    }

    /** [0] = position, [1] = direction (vecteur) de la voiture. */
    private Point2D[] trajet() {
        double depart = MARGE_HAUT + 40;
        Rectangle2D cible = placeCible();
        double virage = cible.getCenterY() - 130;
        double y = centreVue;
        if (y <= virage) {
            return new Point2D[]{new Point2D.Double(voieX(), Math.max(depart, y)), new Point2D.Double(0, 1)};
        }
        double t = Math.min(1, (y - virage) / 260);
        double ease = t * t * (3 - 2 * t);
        double[] px = {voieX(), voieX(), cible.getCenterX() + 110, cible.getCenterX() + 6};
        double[] py = {virage, cible.getCenterY(), cible.getCenterY(), cible.getCenterY()};
        double u = 1 - ease;
        double x = u * u * u * px[0] + 3 * u * u * ease * px[1] + 3 * u * ease * ease * px[2] + ease * ease * ease * px[3];
        double yy = u * u * u * py[0] + 3 * u * u * ease * py[1] + 3 * u * ease * ease * py[2] + ease * ease * ease * py[3];
        double dx = 3 * u * u * (px[1] - px[0]) + 6 * u * ease * (px[2] - px[1]) + 3 * ease * ease * (px[3] - px[2]);
        double dy = 3 * u * u * (py[1] - py[0]) + 6 * u * ease * (py[2] - py[1]) + 3 * ease * ease * (py[3] - py[2]);
        if (Math.abs(dx) + Math.abs(dy) < 1e-6) {
            dx = -1;
            dy = 0;
        }
        return new Point2D[]{new Point2D.Double(x, yy), new Point2D.Double(dx, dy)};
    }

    // ---------- Dessin ----------

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = UITheme.lisse(g0);
        double lc = largeurCarte();

        // fond de la carte
        g.setColor(FOND_CARTE);
        g.fill(new RoundRectangle2D.Double(0, 0, lc, HAUTEUR, 40, 40));
        Shape clip = g.getClip();
        g.clip(new RoundRectangle2D.Double(0, 0, lc, HAUTEUR, 40, 40));
        grille(g, lc);
        zoneSouterrain(g);
        zoneHotel(g);
        zoneStade(g);
        zoneParticulier(g);
        dessinerRoute(g); // la route passe par-dessus le décor (le stade ne la recouvre pas)
        neons(g);
        for (int i = 1; i < ZONES.length; i++) {
            separateur(g, hautZone(i), lc);
        }
        for (int i = 0; i < ZONES.length; i++) {
            puce(g, ZONES[i][0].toUpperCase(), 22, hautZone(i) + 22, i == zoneDe(positionVoiture().getY()));
        }
        dessinerVoitureJoueur(g);
        g.setClip(clip);

        // textes à droite
        for (int i = 0; i < ZONES.length; i++) {
            texteZone(g, i, lc + 60, getWidth() - lc - 60);
        }
        g.dispose();
    }

    private void grille(Graphics2D g, double lc) {
        g.setColor(new Color(255, 255, 255, 8));
        g.setStroke(new BasicStroke(1));
        for (int x = 0; x < lc; x += 40) {
            g.drawLine(x, 0, x, HAUTEUR);
        }
        for (int y = 0; y < HAUTEUR; y += 40) {
            g.drawLine(0, y, (int) lc, y);
        }
    }

    private void dessinerRoute(Graphics2D g) {
        double x = voieX() - LARGEUR_VOIE / 2.0;
        double fin = placeCible().getMaxY() + 40;
        g.setColor(ROUTE);
        g.fill(new Rectangle2D.Double(x, 0, LARGEUR_VOIE, fin));
        g.setColor(TRAIT);
        g.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{14, 12}, 0));
        g.draw(new Line2D.Double(x, 0, x, fin));
        g.draw(new Line2D.Double(x + LARGEUR_VOIE, 0, x + LARGEUR_VOIE, fin));
        // flèches de circulation
        g.setColor(new Color(220, 242, 71, 90));
        for (double y = MARGE_HAUT + 160; y < fin - 120; y += 230) {
            fleche(g, voieX(), y);
        }
        // entrée
        g.setFont(UITheme.texte(12.5f, true));
        g.setColor(GRIS_TEXTE);
        String entree = "ENTRÉE ↓";
        g.drawString(entree, (float) (voieX() - g.getFontMetrics().stringWidth(entree) / 2.0), 30);
    }

    private void fleche(Graphics2D g, double x, double y) {
        Path2D p = new Path2D.Double();
        p.moveTo(x - 9, y - 10);
        p.lineTo(x, y + 2);
        p.lineTo(x + 9, y - 10);
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(p);
    }

    private void separateur(Graphics2D g, double y, double lc) {
        g.setColor(new Color(220, 242, 71, 60));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1, new float[]{6, 8}, 0));
        g.draw(new Line2D.Double(0, y, voieX() - LARGEUR_VOIE / 2.0, y));
        g.draw(new Line2D.Double(voieX() + LARGEUR_VOIE / 2.0, y, lc, y));
    }

    /** Petite étiquette arrondie en haut de chaque zone. */
    private void puce(Graphics2D g, String texte, double x, double y, boolean active) {
        g.setFont(UITheme.texte(12, true));
        FontMetrics fm = g.getFontMetrics();
        double w = fm.stringWidth(texte) + 24;
        g.setColor(active ? UITheme.LIME : new Color(0x2A2B27));
        g.fill(new RoundRectangle2D.Double(x, y, w, 26, 26, 26));
        g.setColor(active ? UITheme.NOIR : GRIS_TEXTE);
        g.drawString(texte, (float) (x + 12), (float) (y + 17.5));
    }

    // ----- Zone 1 : parking souterrain -----

    private void zoneSouterrain(Graphics2D g) {
        double haut = hautZone(0) + 90;
        // type de chaque place : V = voiture, H = hachurée (occupée), E = borne électrique libre, L = libre avec prix
        String gauche = "VHEV";
        String droite = "HLVE";
        for (int i = 0; i < 4; i++) {
            double y = haut + i * 110;
            place(g, voieX() - LARGEUR_VOIE / 2.0 - 160, y, 160, 104, gauche.charAt(i), true, "P 30" + (2 * i + 1));
            place(g, voieX() + LARGEUR_VOIE / 2.0, y, 160, 104, droite.charAt(i), false, "P 30" + (2 * i + 2));
        }
        // piliers
        g.setColor(new Color(0x2C2D29));
        for (int i = 0; i <= 4; i++) {
            double y = haut + i * 110 - 9;
            g.fill(new RoundRectangle2D.Double(voieX() - LARGEUR_VOIE / 2.0 - 186, y, 18, 18, 4, 4));
            g.fill(new RoundRectangle2D.Double(voieX() + LARGEUR_VOIE / 2.0 + 168, y, 18, 18, 4, 4));
        }
    }

    /** Une place de parking vue du dessus, ouverte du côté de la voie. */
    private void place(Graphics2D g, double x, double y, double w, double h, char type, boolean aGauche, String numero) {
        g.setColor(TRAIT);
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new Line2D.Double(x, y, x + w, y));
        g.draw(new Line2D.Double(x, y + h, x + w, y + h));
        double fond = aGauche ? x : x + w;
        g.draw(new Line2D.Double(fond, y, fond, y + h));
        double cx = x + w / 2;
        double cy = y + h / 2;
        switch (type) {
            case 'H':
                Shape ancien = g.getClip();
                g.clip(new Rectangle2D.Double(x + 6, y + 6, w - 12, h - 12));
                UITheme.hachures(g, (int) x + 6, (int) y + 6, (int) w - 12, (int) h - 12, new Color(0x161713), new Color(0xC9A227), 28);
                g.setClip(ancien);
                voiture(g, cx, cy, aGauche ? Math.PI / 2 : -Math.PI / 2, new Color(0xD8D9D3), false);
                break;
            case 'V':
                voiture(g, cx, cy, aGauche ? Math.PI / 2 : -Math.PI / 2, new Color(0x6E6F69), false);
                break;
            case 'E':
                halo(g, cx, cy, 34 + 4 * Math.sin(phase));
                g.setColor(UITheme.LIME);
                g.setStroke(new BasicStroke(2));
                g.draw(new Ellipse2D.Double(cx - 17, cy - 17, 34, 34));
                Icones.eclair(18, UITheme.LIME).paintIcon(this, g, (int) cx - 9, (int) cy - 9);
                break;
            default:
                etiquettePrix(g, cx, cy, "2,50 €/h", numero);
        }
        g.setFont(UITheme.texte(11, false));
        g.setColor(new Color(255, 255, 255, 70));
        g.drawString(numero, (float) (aGauche ? x + 8 : x + w - 44), (float) (y + h - 8));
    }

    private void halo(Graphics2D g, double cx, double cy, double r) {
        RadialGradientPaint p = new RadialGradientPaint(new Point2D.Double(cx, cy), (float) r * 1.6f,
                new float[]{0f, 1f}, new Color[]{new Color(220, 242, 71, 95), new Color(220, 242, 71, 0)});
        Paint avant = g.getPaint();
        g.setPaint(p);
        g.fill(new Ellipse2D.Double(cx - r * 1.6, cy - r * 1.6, r * 3.2, r * 3.2));
        g.setPaint(avant);
    }

    private void etiquettePrix(Graphics2D g, double cx, double cy, String prix, String numero) {
        g.setColor(new Color(0x2A2B27));
        g.fill(new RoundRectangle2D.Double(cx - 50, cy - 26, 100, 52, 14, 14));
        g.setFont(UITheme.texte(15, true));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(Color.WHITE);
        g.drawString(prix, (float) (cx - fm.stringWidth(prix) / 2.0), (float) (cy - 2));
        g.setFont(UITheme.texte(11.5f, false));
        fm = g.getFontMetrics();
        g.setColor(GRIS_TEXTE);
        g.drawString(numero, (float) (cx - fm.stringWidth(numero) / 2.0), (float) (cy + 16));
    }

    // ----- Zone 2 : hôtel -----

    private void zoneHotel(Graphics2D g) {
        double haut = hautZone(1);
        double xBat = voieX() + LARGEUR_VOIE / 2.0 + 46;
        double wBat = largeurCarte() - xBat - 26;
        double yBat = haut + 90;
        double hBat = 300;
        // allée de dépose devant l'hôtel
        g.setColor(ROUTE);
        g.fill(new Rectangle2D.Double(voieX() + LARGEUR_VOIE / 2.0, yBat + 210, 46, 70));
        // bâtiment
        g.setColor(BATIMENT);
        g.fill(new RoundRectangle2D.Double(xBat, yBat, wBat, hBat, 18, 18));
        g.setColor(new Color(0x34352F));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new RoundRectangle2D.Double(xBat, yBat, wBat, hBat, 18, 18));
        // fenêtres allumées
        int cols = Math.max(3, (int) ((wBat - 30) / 34));
        for (int r = 0; r < 6; r++) {
            for (int c = 0; c < cols; c++) {
                boolean allumee = ((r * 7 + c * 3) % 5) < 3;
                g.setColor(allumee ? new Color(0xF2D27A) : new Color(0x2E2F2A));
                g.fill(new RoundRectangle2D.Double(xBat + 18 + c * 34, yBat + 54 + r * 34, 20, 18, 4, 4));
            }
        }
        g.setFont(UITheme.titre(19, true));
        g.setColor(UITheme.LIME);
        g.drawString("HÔTEL ★★★", (float) (xBat + 18), (float) (yBat + 34));
        // auvent d'entrée
        g.setColor(new Color(0x3A3B36));
        g.fill(new RoundRectangle2D.Double(xBat - 10, yBat + 218, 30, 54, 8, 8));

        // places à gauche de la voie
        String types = "VLE";
        for (int i = 0; i < 3; i++) {
            double y = haut + 120 + i * 120;
            char t = types.charAt(i);
            if (t == 'L') {
                placeAvecPrix(g, voieX() - LARGEUR_VOIE / 2.0 - 160, y, "1,80 €/h", "Libre");
            } else {
                place(g, voieX() - LARGEUR_VOIE / 2.0 - 160, y, 160, 104, t, true, "H " + (i + 1));
            }
        }
    }

    private void placeAvecPrix(Graphics2D g, double x, double y, String prix, String sous) {
        g.setColor(TRAIT);
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new Line2D.Double(x, y, x + 160, y));
        g.draw(new Line2D.Double(x, y + 104, x + 160, y + 104));
        g.draw(new Line2D.Double(x, y, x, y + 104));
        etiquettePrix(g, x + 80, y + 52, prix, sous);
    }

    // ----- Zone 3 : stade -----

    private void zoneStade(Graphics2D g) {
        double haut = hautZone(2);
        double h = hauteurZone();
        double cx = voieX() - LARGEUR_VOIE / 2.0 - 40;
        double cy = haut + h * 0.52;
        double rx = largeurCarte() * 0.40;
        double ry = h * 0.36;
        // projecteurs
        for (double[] p : new double[][]{{cx - rx * 0.7, cy - ry * 0.95}, {cx - rx * 0.7, cy + ry * 0.95}}) {
            halo(g, p[0], p[1], 40 + 5 * Math.sin(phase + p[1]));
        }
        // tribunes (anneaux) puis pelouse, uniquement à gauche de la route
        Graphics2D gAvant = g;
        g = (Graphics2D) g.create();
        g.clip(new Rectangle2D.Double(0, haut, voieX() - LARGEUR_VOIE / 2.0, h));
        g.setColor(new Color(0x2A2B27));
        g.fill(new Ellipse2D.Double(cx - rx, cy - ry, rx * 2, ry * 2));
        g.setColor(new Color(0x34352F));
        g.fill(new Ellipse2D.Double(cx - rx * 0.86, cy - ry * 0.84, rx * 1.72, ry * 1.68));
        g.setColor(new Color(0x1E3A22));
        double px = rx * 0.62;
        double py = ry * 0.56;
        g.fill(new RoundRectangle2D.Double(cx - px, cy - py, px * 2, py * 2, 30, 30));
        g.setColor(new Color(255, 255, 255, 70));
        g.setStroke(new BasicStroke(1.6f));
        g.draw(new RoundRectangle2D.Double(cx - px + 10, cy - py + 10, px * 2 - 20, py * 2 - 20, 20, 20));
        g.draw(new Line2D.Double(cx, cy - py + 10, cx, cy + py - 10));
        g.draw(new Ellipse2D.Double(cx - 24, cy - 24, 48, 48));
        g.setFont(UITheme.titre(17, true));
        g.setColor(new Color(255, 255, 255, 150));
        g.drawString("STADE NORD", (float) (cx - 52), (float) (cy - ry * 0.68));
        g.dispose();
        g = gAvant;

        // rangées de places « événement » à droite de la voie
        double x0 = voieX() + LARGEUR_VOIE / 2.0 + 14;
        double largeur = largeurCarte() - x0 - 20;
        int colonnes = 4;
        double cw = largeur / colonnes;
        for (int r = 0; r < 6; r++) {
            for (int c = 0; c < colonnes; c++) {
                double x = x0 + c * cw;
                double y = haut + 100 + r * 62;
                g.setColor(TRAIT);
                g.setStroke(new BasicStroke(1.2f));
                g.draw(new Rectangle2D.Double(x + 4, y, cw - 8, 54));
                boolean prise = ((r * 5 + c * 3) % 4) != 0;
                if (prise) {
                    voiture(g, x + cw / 2, y + 27, -Math.PI / 2, new Color(0x5F605A), false, 0.48);
                }
            }
        }
        // prix de la soirée
        double ex = x0 + largeur / 2;
        double ey = haut + 100 + 6 * 62 + 40;
        g.setColor(UITheme.LIME);
        g.fill(new RoundRectangle2D.Double(ex - 82, ey - 18, 164, 36, 36, 36));
        g.setColor(UITheme.NOIR);
        g.setFont(UITheme.texte(14, true));
        String soir = "Soir de match · 8 €";
        g.drawString(soir, (float) (ex - g.getFontMetrics().stringWidth(soir) / 2.0), (float) (ey + 5));
    }

    // ----- Zone 4 : chez un particulier -----

    private void zoneParticulier(Graphics2D g) {
        double haut = hautZone(3);
        Rectangle2D cible = placeCible();
        // maisons de part et d'autre de la voie
        maison(g, cible.getX() + 10, haut + 80, 150, 120, new Color(0x3A2F2A));
        maison(g, cible.getX() + 10, cible.getMaxY() + 50, 150, 110, new Color(0x2F3A33));
        double xd = voieX() + LARGEUR_VOIE / 2.0 + 60;
        maison(g, xd, haut + 110, 160, 130, new Color(0x2D3140));
        maison(g, xd, haut + 320, 160, 120, new Color(0x3A3A2A));
        // allées privées côté droit
        g.setColor(ROUTE);
        g.fill(new Rectangle2D.Double(voieX() + LARGEUR_VOIE / 2.0, haut + 150, 60, 50));
        g.fill(new Rectangle2D.Double(voieX() + LARGEUR_VOIE / 2.0, haut + 360, 60, 50));
        // arbres
        g.setColor(new Color(0x1F3324));
        for (double[] a : new double[][]{{xd + 210, haut + 90}, {xd + 200, haut + 290}, {cible.getX() + 40, haut + 250}}) {
            if (a[0] < largeurCarte() - 20) {
                g.fill(new Ellipse2D.Double(a[0] - 26, a[1] - 26, 52, 52));
            }
        }
        // TA PLACE : l'allée qui t'attend, lumineuse
        double pulse = 0.5 + 0.5 * Math.sin(phase * 1.4);
        halo(g, cible.getCenterX(), cible.getCenterY(), 70 + 10 * pulse);
        g.setColor(new Color(220, 242, 71, 210));
        g.fill(new RoundRectangle2D.Double(cible.getX(), cible.getY(), cible.getWidth(), cible.getHeight(), 14, 14));
        g.setColor(UITheme.NOIR);
        g.setFont(UITheme.texte(16, true));
        g.drawString("TA PLACE", (float) (cible.getX() + 14), (float) (cible.getY() + 26));
        g.setFont(UITheme.texte(12.5f, false));
        g.drawString("1,20 €/h", (float) (cible.getX() + 14), (float) (cible.getY() + 44));
    }

    private void maison(Graphics2D g, double x, double y, double w, double h, Color toit) {
        g.setColor(toit);
        g.fill(new RoundRectangle2D.Double(x, y, w, h, 10, 10));
        g.setColor(new Color(255, 255, 255, 30));
        g.setStroke(new BasicStroke(2));
        g.draw(new Line2D.Double(x + 8, y + h / 2, x + w - 8, y + h / 2)); // faîtage du toit
        g.setColor(new Color(0xF2D27A));
        g.fill(new RoundRectangle2D.Double(x + w / 2 - 8, y + h / 2 - 22, 16, 12, 3, 3));
    }

    // ----- Néons -----

    private static final Color NEON_LIME = new Color(220, 242, 71);
    private static final Color NEON_CYAN = new Color(90, 225, 255);

    /** Intensité d'un néon (0..1) avec un léger scintillement, différent pour chaque tube. */
    private double intensite(double graine) {
        double s = Math.sin(phase * 3.1 + graine * 7.3) * Math.sin(phase * 1.7 + graine * 3.1);
        return s > 0.93 ? 0.45 : 0.85 + 0.15 * Math.sin(phase * 2 + graine); // petit « clignement » de temps en temps
    }

    /** Tube néon : plusieurs traits de plus en plus fins et lumineux (le halo puis le cœur blanc). */
    private void neon(Graphics2D g0, Shape forme, Color couleur, float epaisseur, double graine) {
        Graphics2D g = (Graphics2D) g0.create();
        double k = intensite(graine);
        float[] largeurs = {epaisseur * 7, epaisseur * 4, epaisseur * 2.2f, epaisseur};
        int[] alphas = {22, 45, 110, 235};
        for (int i = 0; i < largeurs.length; i++) {
            g.setColor(new Color(couleur.getRed(), couleur.getGreen(), couleur.getBlue(), (int) (alphas[i] * k)));
            g.setStroke(new BasicStroke(largeurs[i], BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(forme);
        }
        g.setColor(new Color(255, 255, 255, (int) (200 * k)));
        g.setStroke(new BasicStroke(Math.max(1f, epaisseur * 0.45f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(forme);
        g.dispose();
    }

    /** Texte néon (enseignes) : le texte est dessiné plusieurs fois, flou puis net. */
    private void texteNeon(Graphics2D g0, String texte, Font police, double x, double y, Color couleur, double graine) {
        Graphics2D g = (Graphics2D) g0.create();
        double k = intensite(graine);
        g.setFont(police);
        for (int r = 6; r >= 2; r -= 2) {
            g.setColor(new Color(couleur.getRed(), couleur.getGreen(), couleur.getBlue(), (int) (28 * k)));
            for (int dx = -r; dx <= r; dx += r) {
                for (int dy = -r; dy <= r; dy += r) {
                    g.drawString(texte, (float) (x + dx), (float) (y + dy));
                }
            }
        }
        g.setColor(new Color(couleur.getRed(), couleur.getGreen(), couleur.getBlue(), (int) (255 * k)));
        g.drawString(texte, (float) x, (float) y);
        g.dispose();
    }

    private void neons(Graphics2D g) {
        double bordG = voieX() - LARGEUR_VOIE / 2.0;
        double bordD = voieX() + LARGEUR_VOIE / 2.0;
        double fin = placeCible().getMaxY() + 40;

        // bords de la route
        neon(g, new Line2D.Double(bordG - 3, 0, bordG - 3, fin), NEON_LIME, 1.6f, 0.2);
        neon(g, new Line2D.Double(bordD + 3, 0, bordD + 3, fin), NEON_LIME, 1.6f, 0.9);

        // enseigne « P » à l'entrée
        double px = bordD + 22;
        neon(g, new RoundRectangle2D.Double(px, 12, 34, 34, 10, 10), NEON_CYAN, 2f, 1.4);
        texteNeon(g, "P", UITheme.texte(22, true), px + 10, 37, NEON_CYAN, 1.4);

        // tubes fluorescents au plafond du parking souterrain
        double haut = hautZone(0) + 90;
        for (int i = 0; i < 4; i++) {
            double y = haut + i * 110 + 52;
            neon(g, new Line2D.Double(bordG - 140, y, bordG - 30, y), NEON_CYAN, 2.2f, i * 0.37);
            neon(g, new Line2D.Double(bordD + 30, y, bordD + 140, y), NEON_CYAN, 2.2f, i * 0.53 + 2);
        }

        // hôtel : contour du bâtiment et enseigne
        double xBat = bordD + 46;
        double wBat = largeurCarte() - xBat - 26;
        double yBat = hautZone(1) + 90;
        neon(g, new RoundRectangle2D.Double(xBat - 4, yBat - 4, wBat + 8, 308, 22, 22), new Color(255, 120, 200), 1.6f, 3.3);
        texteNeon(g, "HÔTEL ★★★", UITheme.titre(19, true), xBat + 18, yBat + 34, NEON_LIME, 3.7);

        // stade : anneau lumineux autour des tribunes
        double h = hauteurZone();
        double cx = bordG - 40;
        double cy = hautZone(2) + h * 0.52;
        double rx = largeurCarte() * 0.40;
        double ry = h * 0.36;
        Graphics2D gs = (Graphics2D) g.create();
        gs.clip(new Rectangle2D.Double(0, 0, bordG - 10, HAUTEUR)); // l'anneau ne déborde pas sur la route
        neon(gs, new Ellipse2D.Double(cx - rx - 6, cy - ry - 6, rx * 2 + 12, ry * 2 + 12), NEON_LIME, 2f, 4.1);
        gs.dispose();

        // TA PLACE : contour qui pulse
        Rectangle2D cible = placeCible();
        neon(g, new RoundRectangle2D.Double(cible.getX() - 6, cible.getY() - 6, cible.getWidth() + 12, cible.getHeight() + 12, 18, 18),
                NEON_LIME, 2.2f + (float) (0.8 * Math.sin(phase * 1.4)), 5.2);
    }

    // ----- Voitures -----

    private void dessinerVoitureJoueur(Graphics2D g) {
        Point2D[] t = trajet();
        double angle = Math.atan2(-t[1].getX(), t[1].getY());
        double x = t[0].getX();
        double y = t[0].getY();
        // traînées de vitesse derrière la voiture
        if (vitesse > 2) {
            Graphics2D gt = (Graphics2D) g.create();
            gt.translate(x, y);
            gt.rotate(angle);
            float alpha = (float) Math.min(0.55, vitesse / 60);
            gt.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = -2; i <= 2; i++) {
                double longueur = 40 + vitesse * 3 * (1 - Math.abs(i) * 0.2);
                gt.setPaint(new GradientPaint(0, -60, new Color(1f, 1f, 1f, alpha), 0, (float) (-60 - longueur), new Color(1f, 1f, 1f, 0f)));
                gt.draw(new Line2D.Double(i * 11, -62, i * 11, -62 - longueur));
            }
            gt.dispose();
        }
        voiture(g, x, y, angle, new Color(0xF1F2EE), true);
    }

    private void voiture(Graphics2D g, double cx, double cy, double angle, Color carrosserie, boolean phares) {
        voiture(g, cx, cy, angle, carrosserie, phares, 1.0);
    }

    /** Voiture vue du dessus, avant vers le bas (angle 0). */
    private void voiture(Graphics2D g0, double cx, double cy, double angle, Color carrosserie, boolean phares, double echelle) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(cx, cy);
        g.rotate(angle);
        g.scale(echelle * 0.62, echelle * 0.62);
        if (phares) {
            for (int s = -1; s <= 1; s += 2) {
                Path2D faisceau = new Path2D.Double();
                faisceau.moveTo(s * 18, 56);
                faisceau.lineTo(s * 70, 260);
                faisceau.lineTo(s * 4, 260);
                faisceau.closePath();
                g.setPaint(new GradientPaint(0, 56, new Color(242, 248, 210, 110), 0, 260, new Color(242, 248, 210, 0)));
                g.fill(faisceau);
            }
        }
        // ombre
        g.setColor(new Color(0, 0, 0, 110));
        g.fill(new RoundRectangle2D.Double(-30, -56, 64, 120, 30, 30));
        // carrosserie
        g.setPaint(new GradientPaint(-32, 0, carrosserie.darker(), 0, 0, carrosserie, true));
        g.fill(new RoundRectangle2D.Double(-32, -60, 64, 120, 30, 30));
        // vitres
        g.setColor(new Color(0x1B1C1A));
        g.fill(new RoundRectangle2D.Double(-24, 12, 48, 24, 12, 12));  // pare-brise
        g.fill(new RoundRectangle2D.Double(-22, -44, 44, 16, 10, 10)); // lunette arrière
        g.setColor(new Color(255, 255, 255, 40));
        g.fill(new RoundRectangle2D.Double(-24, -26, 48, 36, 10, 10)); // toit
        // rétroviseurs
        g.setColor(carrosserie.darker());
        g.fill(new Ellipse2D.Double(-38, 14, 10, 8));
        g.fill(new Ellipse2D.Double(28, 14, 10, 8));
        // feux avant et arrière
        g.setColor(phares ? new Color(0xF6FADF) : new Color(0xBDBEB8));
        g.fill(new RoundRectangle2D.Double(-26, 52, 14, 6, 4, 4));
        g.fill(new RoundRectangle2D.Double(12, 52, 14, 6, 4, 4));
        g.setColor(new Color(0xE0453A));
        g.fill(new RoundRectangle2D.Double(-26, -60, 14, 5, 4, 4));
        g.fill(new RoundRectangle2D.Double(12, -60, 14, 5, 4, 4));
        g.dispose();
    }

    // ----- Textes de droite -----

    private void texteZone(Graphics2D g0, int i, double x, double largeur) {
        double e = eclat[i];
        Graphics2D g = (Graphics2D) g0.create();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (0.28 + 0.72 * e)));
        double decalage = (1 - e) * 18;
        double y = hautZone(i) + 40;

        // barre lime à gauche du bloc actif
        g.setColor(UITheme.LIME);
        g.fill(new RoundRectangle2D.Double(x - 24, y, 4, 470 * e, 4, 4));
        x += decalage;

        // photo du type de parking, recadrée dans une carte arrondie
        double hPhoto = Math.min(220, largeur * 0.52);
        if (photos[i] != null) {
            Graphics2D gp = (Graphics2D) g.create();
            gp.translate(x, y);
            gp.clip(new RoundRectangle2D.Double(0, 0, largeur - decalage, hPhoto, 28, 28));
            UITheme.dessinerCouvrant(gp, photos[i], (int) (largeur - decalage), (int) hPhoto);
            gp.setPaint(new GradientPaint(0, (float) (hPhoto * 0.5), new Color(0, 0, 0, 0), 0, (float) hPhoto, new Color(0, 0, 0, 150)));
            gp.fillRect(0, 0, (int) largeur, (int) hPhoto);
            gp.dispose();
        }
        y += hPhoto + 28;

        g.setFont(UITheme.texte(12.5f, true));
        g.setColor(UITheme.LIME);
        g.drawString(ZONES[i][0].toUpperCase(), (float) x, (float) y);
        g.setColor(Color.WHITE);
        g.setFont(UITheme.titre(31, false));
        y = texteCoupe(g, ZONES[i][1], x, y + 40, largeur, 37);
        g.setFont(UITheme.titre(31, true));
        y = texteCoupe(g, ZONES[i][2], x, y, largeur, 37);
        g.setFont(UITheme.texte(16, false));
        g.setColor(new Color(0xC9CAC4));
        y = texteCoupe(g, ZONES[i][3], x, y + 8, largeur, 24);
        // mots-clés
        double tx = x;
        y += 18;
        g.setFont(UITheme.texte(13, true));
        FontMetrics fm = g.getFontMetrics();
        for (String mot : ZONES[i][4].split("\\|")) {
            double w = fm.stringWidth(mot) + 24;
            if (tx + w > x + largeur) {
                tx = x;
                y += 38;
            }
            g.setColor(new Color(0x262724));
            g.fill(new RoundRectangle2D.Double(tx, y - 20, w, 30, 30, 30));
            g.setColor(new Color(0xDADAD5));
            g.drawString(mot, (float) (tx + 12), (float) y);
            tx += w + 8;
        }
        g.setFont(UITheme.titre(22, true));
        g.setColor(UITheme.LIME);
        g.drawString(ZONES[i][5], (float) x, (float) (y + 44));
        g.dispose();
    }

    /** Écrit un texte en passant à la ligne ; renvoie la position de la ligne suivante. */
    private static double texteCoupe(Graphics2D g, String texte, double x, double y, double largeur, double interligne) {
        FontMetrics fm = g.getFontMetrics();
        StringBuilder ligne = new StringBuilder();
        for (String mot : texte.split(" ")) {
            String essai = ligne.length() == 0 ? mot : ligne + " " + mot;
            if (fm.stringWidth(essai) > largeur && ligne.length() > 0) {
                g.drawString(ligne.toString(), (float) x, (float) y);
                y += interligne;
                ligne = new StringBuilder(mot);
            } else {
                ligne = new StringBuilder(essai);
            }
        }
        if (ligne.length() > 0) {
            g.drawString(ligne.toString(), (float) x, (float) y);
            y += interligne;
        }
        return y;
    }
}
