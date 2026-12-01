package com.parking.ui.gui;

import org.jcodec.api.FrameGrab;
import org.jcodec.common.io.NIOUtils;
import org.jcodec.common.model.Picture;
import org.jcodec.scale.AWTUtil;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Panneau dont le fond est une vidéo en boucle (sans le son), assombrie pour garder le texte lisible.
 *
 * Java ne sait pas lire une vidéo tout seul : la bibliothèque JCodec décode la vidéo une seule fois,
 * dans un fil d'exécution en arrière-plan. Chaque image est gardée compressée (JPEG) en mémoire,
 * puis rejouée en boucle à 30 images par seconde. En attendant les premières images, ou si la vidéo
 * est introuvable, on affiche une photo de secours.
 */
public class VideoFond extends JPanel {
    private static final int IMAGES_PAR_SECONDE = 30;
    /** On ne garde que la bande centrale de la vidéo (verticale, 720 x 1280) : c'est elle qu'on voit. */
    private static final int HAUTEUR_BANDE = 460;

    private final List<byte[]> images = Collections.synchronizedList(new ArrayList<>());
    private volatile boolean decodageTermine = false;
    private boolean decodageLance = false;

    private final String cheminVideo;
    private final Image secours;
    private BufferedImage imageCourante;
    private int index = 0;
    private final Timer minuterie = new Timer(1000 / IMAGES_PAR_SECONDE, e -> imageSuivante());

    public VideoFond(String cheminVideo, String photoDeSecours) {
        super(new BorderLayout());
        this.cheminVideo = cheminVideo;
        this.secours = UITheme.image(photoDeSecours);
        setOpaque(true);
        setBackground(UITheme.NOIR);
        // la vidéo ne tourne que lorsque l'écran est affiché (économise le processeur)
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) {
                    demarrer();
                } else {
                    minuterie.stop();
                }
            }
        });
    }

    public void demarrer() {
        if (!decodageLance) {
            decodageLance = true;
            Thread t = new Thread(this::decoder, "decodage-video");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            t.start();
        }
        minuterie.start();
    }

    /** Nombre d'images déjà prêtes (utile pour les tests). */
    public int imagesPretes() {
        return images.size();
    }

    // ---------- Lecture ----------

    private void imageSuivante() {
        int n = images.size();
        if (n == 0) {
            return;
        }
        if (index >= n) {
            if (!decodageTermine) {
                return; // le décodage n'a pas encore rattrapé la lecture : on garde l'image actuelle
            }
            index = 0; // boucle
        }
        try {
            imageCourante = ImageIO.read(new ByteArrayInputStream(images.get(index)));
        } catch (Exception e) {
            imageCourante = null;
        }
        index++;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = UITheme.lisse(g0);
        int w = getWidth();
        int h = getHeight();
        UITheme.dessinerCouvrant(g, imageCourante != null ? imageCourante : secours, w, h);
        // voile : plus sombre à gauche, là où se trouve le texte, et en bas
        g.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 205), w * 0.75f, 0, new Color(0, 0, 0, 95)));
        g.fillRect(0, 0, w, h);
        g.setPaint(new GradientPaint(0, h * 0.6f, new Color(0, 0, 0, 0), 0, h, new Color(0, 0, 0, 170)));
        g.fillRect(0, 0, w, h);
        g.dispose();
    }

    // ---------- Décodage (en arrière-plan) ----------

    private void decoder() {
        try {
            File fichier = trouverVideo();
            if (fichier == null) {
                return; // pas de vidéo : la photo de secours reste affichée
            }
            ImageWriter jpeg = ImageIO.getImageWritersByFormatName("jpg").next();
            ImageWriteParam qualite = jpeg.getDefaultWriteParam();
            qualite.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            qualite.setCompressionQuality(0.85f);

            FrameGrab lecteur = FrameGrab.createFrameGrab(NIOUtils.readableChannel(fichier));
            Picture image;
            while ((image = lecteur.getNativeFrame()) != null) {
                BufferedImage complete = AWTUtil.toBufferedImage(image);
                int bande = Math.min(HAUTEUR_BANDE, complete.getHeight());
                BufferedImage centre = complete.getSubimage(0, (complete.getHeight() - bande) / 2, complete.getWidth(), bande);
                ByteArrayOutputStream sortie = new ByteArrayOutputStream();
                try (ImageOutputStream flux = ImageIO.createImageOutputStream(sortie)) {
                    jpeg.setOutput(flux);
                    jpeg.write(null, new IIOImage(centre, null, null), qualite);
                }
                images.add(sortie.toByteArray());
            }
            jpeg.dispose();
        } catch (Exception e) {
            System.err.println("Vidéo d'accueil interrompue après " + images.size() + " images : " + e);
            e.printStackTrace();
        } finally {
            decodageTermine = true;
        }
    }

    /** Cherche la vidéo dans le dossier du projet, sinon dans le classpath (copiée dans un fichier temporaire). */
    private File trouverVideo() throws Exception {
        File local = new File("src/gareo-assets/" + cheminVideo);
        if (local.isFile()) {
            return local;
        }
        try (InputStream in = VideoFond.class.getClassLoader().getResourceAsStream("gareo-assets/" + cheminVideo)) {
            if (in == null) {
                return null;
            }
            File temp = File.createTempFile("gareo-video", ".mp4");
            temp.deleteOnExit();
            Files.copy(in, temp.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return temp;
        }
    }
}
