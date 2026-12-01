package com.parking.ui.gui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;

/**
 * Fond animé « cinéma » pour l'accueil, dessiné en temps réel (aucune vidéo à charger) :
 *  - les photos de parking avancent lentement (léger zoom et glissement, effet « Ken Burns ») ;
 *  - elles se fondent l'une dans l'autre ;
 *  - des traînées de lumière néon passent en diagonale, comme des phares.
 * Les positions sont calculées en nombres décimaux (sans arrondi au pixel) : le mouvement est
 * parfaitement régulier, sans tremblement. Disponible immédiatement, et net car les photos sont en haute définition.
 */
public class FondAnime extends JPanel {
    private static final double DUREE_PHOTO = 8.0;  // secondes par photo
    private static final double DUREE_FONDU = 1.6;  // secondes de fondu entre deux photos
    private static final double ZOOM = 0.10;        // la photo grossit de 10 % pendant son passage

    private final List<Image> photos = new ArrayList<>();
    private final long debut = System.currentTimeMillis();
    private final Timer minuterie = new Timer(16, e -> repaint());

    public FondAnime(String... chemins) {
        super(new BorderLayout());
        for (String c : chemins) {
            Image img = UITheme.image(c);
            if (img != null && img.getWidth(null) > 0) {
                photos.add(img);
            }
        }
        setOpaque(true);
        setBackground(UITheme.NOIR);
        // l'animation ne tourne que lorsque l'écran est affiché
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) {
                    minuterie.start();
                } else {
                    minuterie.stop();
                }
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = UITheme.lisse(g0);
        int w = getWidth();
        int h = getHeight();
        double t = (System.currentTimeMillis() - debut) / 1000.0;

        if (!photos.isEmpty()) {
            int n = photos.size();
            int actuelle = (int) (t / DUREE_PHOTO) % n;
            double dansPhoto = t % DUREE_PHOTO;
            dessinerPhoto(g, actuelle, dansPhoto, w, h, 1f);
            // fondu vers la photo suivante pendant les dernières secondes
            double resteAvantSuivante = DUREE_PHOTO - dansPhoto;
            if (n > 1 && resteAvantSuivante < DUREE_FONDU) {
                float alpha = (float) (1 - resteAvantSuivante / DUREE_FONDU);
                dessinerPhoto(g, (actuelle + 1) % n, -resteAvantSuivante, w, h, alpha);
            }
        }

        trainees(g, w, h, t);

        // voile : plus sombre à gauche, là où se trouve le texte, et en bas
        g.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 205), w * 0.75f, 0, new Color(0, 0, 0, 95)));
        g.fillRect(0, 0, w, h);
        g.setPaint(new GradientPaint(0, h * 0.6f, new Color(0, 0, 0, 0), 0, h, new Color(0, 0, 0, 170)));
        g.fillRect(0, 0, w, h);
        g.dispose();
    }

    /**
     * Dessine une photo recadrée pour couvrir la zone, zoomée et décalée selon le temps passé (en secondes, peut être
     * négatif pendant le fondu d'entrée). Une photo sur deux glisse vers la gauche, l'autre vers la droite.
     */
    private void dessinerPhoto(Graphics2D g0, int index, double secondes, int w, int h, float alpha) {
        Image img = photoPourTaille(index, w, h);
        double iw = img.getWidth(null);
        double ih = img.getHeight(null);
        double p = Math.max(0, Math.min(1, (secondes + DUREE_FONDU) / (DUREE_PHOTO + DUREE_FONDU))); // 0 → 1
        double lisse = p * p * (3 - 2 * p);
        double echelle = Math.max(w / iw, h / ih) * (1 + ZOOM * lisse) * 1.04;
        double debordX = iw * echelle - w;
        double debordY = ih * echelle - h;
        double sens = index % 2 == 0 ? 1 : -1;
        double x = -debordX / 2 - sens * debordX * 0.35 * (lisse - 0.5);
        double y = -debordY / 2 - debordY * 0.2 * (lisse - 0.5);

        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        AffineTransform tr = new AffineTransform();
        tr.translate(x, y);
        tr.scale(echelle, echelle);
        g.drawImage(img, tr, null);
        g.dispose();
    }

    // Photos réduites une seule fois à la taille utile (dessin rapide à chaque image)
    private final List<java.awt.image.BufferedImage> photosReduites = new ArrayList<>();
    private int largeurReduite = -1;
    private int hauteurReduite = -1;

    private Image photoPourTaille(int index, int w, int h) {
        if (w != largeurReduite || h != hauteurReduite) {
            photosReduites.clear();
            for (Image img : photos) {
                double iw = img.getWidth(null);
                double ih = img.getHeight(null);
                double echelle = Math.min(1, Math.max(w / iw, h / ih) * (1 + ZOOM) * 1.06);
                int rw = (int) Math.ceil(iw * echelle);
                int rh = (int) Math.ceil(ih * echelle);
                java.awt.image.BufferedImage r = new java.awt.image.BufferedImage(rw, rh, java.awt.image.BufferedImage.TYPE_INT_RGB);
                Graphics2D g = r.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g.drawImage(img, 0, 0, rw, rh, null);
                g.dispose();
                photosReduites.add(r);
            }
            largeurReduite = w;
            hauteurReduite = h;
        }
        return photosReduites.get(index);
    }

    /** Traînées de lumière (lime et cyan) qui glissent lentement en diagonale. */
    private void trainees(Graphics2D g0, int w, int h, double t) {
        Graphics2D g = (Graphics2D) g0.create();
        g.rotate(-0.35, w / 2.0, h / 2.0);
        double[][] traits = {
                // position verticale (fraction de h), vitesse (px/s), longueur, épaisseur, décalage, couleur (0 = lime, 1 = cyan)
                {0.30, 260, 420, 3, 0, 0},
                {0.52, 190, 520, 2, 700, 1},
                {0.68, 320, 360, 2.5, 1300, 0},
                {0.82, 230, 600, 2, 400, 1}};
        double parcours = w + 1400;
        for (double[] tr : traits) {
            double x = ((t * tr[1] + tr[4]) % parcours) - 700;
            double y = h * tr[0];
            Color c = tr[5] == 0 ? new Color(220, 242, 71) : new Color(90, 225, 255);
            for (int couche = 3; couche >= 0; couche--) {
                float epaisseur = (float) (tr[3] * (1 + couche * 2.2));
                int alphaTete = couche == 0 ? 200 : 40 / couche;
                g.setPaint(new GradientPaint((float) x, 0, new Color(c.getRed(), c.getGreen(), c.getBlue(), 0),
                        (float) (x + tr[2]), 0, new Color(c.getRed(), c.getGreen(), c.getBlue(), alphaTete)));
                g.setStroke(new BasicStroke(epaisseur, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine((int) x, (int) y, (int) (x + tr[2]), (int) y);
            }
        }
        g.dispose();
    }
}
