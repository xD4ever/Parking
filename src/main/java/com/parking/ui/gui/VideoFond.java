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
import java.util.List;

/**
 * Panneau dont le fond est une vidéo en boucle (sans le son), assombrie pour garder le texte lisible.
 *
 * Java ne sait pas lire une vidéo tout seul : la bibliothèque JCodec décode la vidéo une seule fois,
 * en arrière-plan. Chaque image est gardée compressée (JPEG) en mémoire.
 * Pour une lecture fluide :
 *  - la photo de secours reste affichée tant que toute la vidéo n'est pas prête, puis se fond dans la vidéo ;
 *  - l'image affichée dépend de l'horloge (vitesse régulière, pas de ralentissement) ;
 *  - la fin de la vidéo se fond dans son début : la boucle ne fait pas de saut.
 */
public class VideoFond extends JPanel {
    private static final int IMAGES_PAR_SECONDE = 30;
    /** Nombre d'images pendant lesquelles la fin de la vidéo se fond dans son début. */
    private static final int FONDU_BOUCLE = 24;
    /** Durée du fondu photo → vidéo au démarrage, en millisecondes. */
    private static final int FONDU_DEPART_MS = 900;
    /** On ne garde que la bande centrale de la vidéo (verticale, 720 x 1280) : c'est elle qu'on voit. */
    private static final int HAUTEUR_BANDE = 460;

    private final List<byte[]> images = new ArrayList<>(); // rempli par le décodeur, lu après la fin
    private volatile boolean videoPrete = false;
    private boolean decodageLance = false;

    private final String cheminVideo;
    private final Image secours;
    private long debutLecture = -1;

    // images affichées (décodées seulement quand elles changent)
    private int numeroAffiche = -1;
    private int numeroFondu = -1;
    private BufferedImage image;
    private BufferedImage imageFondu;
    private float alphaFondu = 0;
    private float alphaVideo = 0;

    private final Timer minuterie = new Timer(15, e -> avancer());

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

    /** Vrai quand toute la vidéo est décodée et que la lecture peut commencer. */
    public boolean estPrete() {
        return videoPrete;
    }

    // ---------- Lecture ----------

    private void avancer() {
        if (!videoPrete || images.size() <= 2 * FONDU_BOUCLE) {
            return; // on garde la photo de secours
        }
        long maintenant = System.currentTimeMillis();
        if (debutLecture < 0) {
            debutLecture = maintenant;
        }
        long ecoule = maintenant - debutLecture;
        alphaVideo = (float) Math.min(1, ecoule / (double) FONDU_DEPART_MS);

        // position dans la boucle : on joue les images FONDU..n-1, la fin étant fondue avec 0..FONDU-1
        int n = images.size();
        int longueurBoucle = n - FONDU_BOUCLE;
        int position = (int) ((ecoule * IMAGES_PAR_SECONDE / 1000) % longueurBoucle);
        int numero = FONDU_BOUCLE + position;
        int debutFondu = n - FONDU_BOUCLE;
        int numeroDebut = numero >= debutFondu ? numero - debutFondu : -1;

        boolean change = false;
        if (numero != numeroAffiche) {
            image = lire(numero);
            numeroAffiche = numero;
            change = true;
        }
        if (numeroDebut != numeroFondu) {
            imageFondu = numeroDebut >= 0 ? lire(numeroDebut) : null;
            alphaFondu = numeroDebut >= 0 ? (numeroDebut + 1) / (float) FONDU_BOUCLE : 0;
            numeroFondu = numeroDebut;
            change = true;
        }
        if (change || alphaVideo < 1) {
            repaint();
        }
    }

    private BufferedImage lire(int numero) {
        try {
            return ImageIO.read(new ByteArrayInputStream(images.get(numero)));
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = UITheme.lisse(g0);
        int w = getWidth();
        int h = getHeight();
        if (alphaVideo < 1 || image == null) {
            UITheme.dessinerCouvrant(g, secours, w, h);
        }
        if (image != null) {
            Graphics2D gv = (Graphics2D) g.create();
            gv.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alphaVideo));
            UITheme.dessinerCouvrant(gv, image, w, h);
            if (imageFondu != null) {
                gv.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alphaVideo * alphaFondu));
                UITheme.dessinerCouvrant(gv, imageFondu, w, h);
            }
            gv.dispose();
        }
        // voile : plus sombre à gauche, là où se trouve le texte, et en bas
        g.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 205), w * 0.75f, 0, new Color(0, 0, 0, 95)));
        g.fillRect(0, 0, w, h);
        g.setPaint(new GradientPaint(0, h * 0.6f, new Color(0, 0, 0, 0), 0, h, new Color(0, 0, 0, 170)));
        g.fillRect(0, 0, w, h);
        g.dispose();
    }

    // ---------- Décodage (en arrière-plan) ----------

    private void decoder() {
        List<byte[]> decodees = new ArrayList<>();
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
                decodees.add(sortie.toByteArray());
            }
            jpeg.dispose();
        } catch (Exception e) {
            System.err.println("Vidéo d'accueil interrompue après " + decodees.size() + " images : " + e);
        }
        // on ne passe à la vidéo qu'une fois toutes les images prêtes : la lecture ne s'arrêtera jamais
        List<byte[]> finales = decodees;
        SwingUtilities.invokeLater(() -> {
            images.addAll(finales);
            videoPrete = true;
        });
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
