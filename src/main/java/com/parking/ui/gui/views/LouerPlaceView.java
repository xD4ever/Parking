package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Mise en location d'une place en 4 étapes (maquettes p.9 à p.12) :
 * 1. parking et place, 2. accès et clés, 3. créneaux, 4. vérification par un administrateur.
 */
public class LouerPlaceView extends JPanel {
    private static final String[][] ETAPES = {
            {"Parking et place", "Adresse, type, tarif"},
            {"Accès et clés", "Badge, code, description"},
            {"Créneaux", "Quand la place est libre"},
            {"Vérification", "Validée par un admin"}};

    private final Consumer<Screen> navigate;
    private final JPanel conteneur = new JPanel(new BorderLayout());
    private int etape = 0;

    // Valeurs gardées d'une étape à l'autre
    private final Champ.Texte tarif = Champ.texte("1,80", UITheme.CHAMP);
    private final GrilleCreneaux grille = new GrilleCreneaux();
    private final JLabel resume = UITheme.paragraphe("", 16, new Color(0xD8D9D3), 700);

    public LouerPlaceView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout());
        conteneur.setOpaque(false);
        add(Page.defilante(conteneur, UITheme.FOND, 30, 48), BorderLayout.CENTER);
        // le résumé des revenus suit le planning et le tarif
        grille.auChangement(this::majResume);
        tarif.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { majResume(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { majResume(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { majResume(); }
        });
        allerEtape(0);
    }

    /** Affiche l'étape demandée (0 à 3). */
    public void allerEtape(int numero) {
        etape = numero;
        JComponent contenu;
        switch (numero) {
            case 1:
                contenu = etapeAcces();
                break;
            case 2:
                contenu = etapeCreneaux();
                break;
            case 3:
                contenu = etapeVerification();
                break;
            default:
                contenu = etapeParking();
        }
        JPanel corps = new JPanel(new BorderLayout(28, 0));
        corps.setOpaque(false);
        JPanel gauche = new JPanel(new BorderLayout());
        gauche.setOpaque(false);
        gauche.add(etapes(), BorderLayout.NORTH);
        corps.add(gauche, BorderLayout.WEST);
        corps.add(contenu, BorderLayout.CENTER);
        conteneur.removeAll();
        conteneur.add(corps);
        conteneur.revalidate();
        conteneur.repaint();
    }

    // ---------- Colonne des étapes ----------

    private JComponent etapes() {
        Pile p = new Pile();
        p.ajouter(UITheme.surTitre("Louer ma place", new Color(0xB9BAB4)));
        p.espace(18);
        for (int i = 0; i < ETAPES.length; i++) {
            p.ajouter(etapeMenu(i));
            p.espace(6);
        }
        Carte c = new Carte(UITheme.NOIR).rayon(34).marge(26, 24, 20, 24);
        c.add(p);
        c.largeur(316);
        return c;
    }

    private JComponent etapeMenu(int i) {
        boolean active = i == etape;
        boolean faite = i < etape;
        JComponent rond = new JComponent() {
            {
                setPreferredSize(new Dimension(34, 34));
            }

            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = UITheme.lisse(g0);
                if (active || faite) {
                    g.setColor(UITheme.LIME);
                    g.fillOval(0, 0, 33, 33);
                } else {
                    g.setColor(new Color(0x6B6C67));
                    g.setStroke(new BasicStroke(1.5f));
                    g.drawOval(1, 1, 31, 31);
                }
                if (faite) {
                    Icones.coche(18, UITheme.NOIR).paintIcon(this, g, 8, 8);
                } else {
                    g.setColor(active ? UITheme.NOIR : new Color(0xB9BAB4));
                    g.setFont(UITheme.texte(15, true));
                    String n = String.valueOf(i + 1);
                    FontMetrics fm = g.getFontMetrics();
                    g.drawString(n, (34 - fm.stringWidth(n)) / 2, (34 + fm.getAscent() - fm.getDescent()) / 2);
                }
                g.dispose();
            }
        };
        Pile textes = new Pile();
        textes.ajouter(UITheme.texte(ETAPES[i][0], 16.5f, true, Color.WHITE));
        textes.espace(2);
        textes.ajouter(UITheme.texte(faite ? "Terminé" : ETAPES[i][1], 14, false, new Color(0xB9BAB4)));
        Ligne l = new Ligne(14);
        l.ajouter(rond);
        l.ajouterEtire(textes);
        Carte c = new Carte(active ? new Color(0x1C1E12) : null).rayon(20).marge(12, 12);
        if (active) {
            c.bord(UITheme.LIME, 2f);
        }
        c.add(l);
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                allerEtape(i);
            }
        });
        return c;
    }

    // ---------- Étape 1 : parking et place ----------

    private JComponent etapeParking() {
        Pile p = entete("Ajouter", "un parking ou une place");

        // Le parking
        Champ.Texte nom = Champ.texte("Résidence Les Tilleuls", UITheme.CHAMP);
        Champ.Texte adresse = Champ.texte("12 rue Lomprez, 59300 Valenciennes", UITheme.CHAMP);
        JComboBox<String> mesParkings = Champ.liste(UITheme.CHAMP, "Résidence Les Tilleuls · 12 rue Lomprez");
        hauteur(nom, adresse, mesParkings);
        JPanel champsParking = new JPanel(new CardLayout());
        champsParking.setOpaque(false);
        champsParking.add(UITheme.grille(3, 16, UITheme.champ("Parking", true, mesParkings), new JLabel(), new JLabel()), "existant");
        champsParking.add(UITheme.grille(3, 16, UITheme.champ("Nom du parking", true, nom),
                UITheme.champ("Adresse", true, adresse), new JLabel()), "nouveau");
        Selecteur choixParking = new Selecteur(Bouton.Style.NOIR, Bouton.Style.GRIS);
        Ligne boutonsParking = new Ligne(10);
        boutonsParking.ajouter(choixParking.ajouter("Un de mes parkings").marges(13, 18).taille(15.5f));
        boutonsParking.ajouter(choixParking.ajouter("Nouveau parking").marges(13, 18).taille(15.5f));
        choixParking.auChangement(i -> ((CardLayout) champsParking.getLayout()).show(champsParking, i == 0 ? "existant" : "nouveau"));
        choixParking.choisir(1);

        Pile parking = new Pile();
        parking.ajouter(UITheme.titreSection("Le parking", 21));
        parking.espace(14);
        parking.ajouter(boutonsParking);
        parking.espace(16);
        parking.ajouter(champsParking);
        parking.espace(14);
        parking.ajouter(UITheme.texte("La position GPS (latitude, longitude) est calculée à partir de l'adresse.", 14.5f, false, UITheme.TEXTE_DOUX));

        // La place
        Champ.Texte numero = Champ.texte("3", UITheme.CHAMP);
        hauteur(numero, tarif);
        Pile place = new Pile();
        place.ajouter(UITheme.titreSection("La place", 21));
        place.espace(16);
        place.ajouter(UITheme.grille(3, 16, UITheme.champ("Numéro de la place", true, numero),
                UITheme.champ("Tarif horaire (€)", true, tarif), new JLabel()));
        place.espace(18);
        place.ajouter(UITheme.libelle("Type de place", true));
        place.espace(10);
        place.ajouter(tuiles(new String[][]{{"Standard", "citadine, berline"}, {"Électrique", "avec borne"}, {"Camion", "grand gabarit"}},
                UITheme.LIME, UITheme.CHAMP, null, true));
        place.espace(14);
        place.ajouter(UITheme.texte("Prix moyen dans ta zone : 1,60 € à 2,20 € de l'heure.", 14.5f, false, UITheme.TEXTE_DOUX));

        p.ajouter(carteBlanche(parking));
        p.espace(18);
        p.ajouter(carteBlanche(place));
        p.espace(18);
        p.ajouter(boutons("Annuler", () -> navigate.accept(Screen.HOME), "Suivant : accès et clés", () -> allerEtape(1)));
        return p;
    }

    // ---------- Étape 2 : accès et clés ----------

    private JComponent etapeAcces() {
        Pile p = entete("Comment", "on y accède ?");

        Selecteur acces = new Selecteur(Bouton.Style.NOIR, Bouton.Style.GRIS);
        Ligne choixAcces = new Ligne(10);
        for (String a : new String[]{"Accès libre", "Code portail", "Badge", "Clé", "Télécommande"}) {
            choixAcces.ajouter(acces.ajouter(a).marges(13, 18).taille(15.5f));
        }
        acces.choisir(3);

        Pile cles = new Pile();
        cles.ajouter(UITheme.libelle("Type d'accès", true));
        cles.espace(10);
        cles.ajouter(choixAcces);
        cles.espace(18);
        cles.ajouter(UITheme.libelle("Où récupérer la clé ?", true));
        cles.espace(10);
        cles.ajouter(tuiles(new String[][]{
                {"Boîte à clés", "Code envoyé après paiement, clé à remettre à la fin."},
                {"En main propre", "Rendez-vous fixé par messagerie."},
                {"Chez un commerçant", "Point relais clés partenaire, ouvert 8 h – 20 h."}},
                UITheme.LIME_PALE, new Color(0xF1F2EE), UITheme.NOIR, false));

        Champ.Texte hauteurMax = Champ.texte("1,90", UITheme.CHAMP);
        hauteur(hauteurMax);
        Ligne photos = new Ligne(10);
        photos.ajouter(new Photo("Entrée"));
        photos.ajouter(new Photo("Place + n°"));
        photos.ajouter(new Photo(null));
        Pile blocPhotos = new Pile();
        blocPhotos.ajouter(UITheme.libelle("Photos (3 minimum)", true));
        blocPhotos.espace(8);
        blocPhotos.ajouter(photos);

        Pile description = new Pile();
        description.ajouter(UITheme.champ("Description pour le conducteur", false,
                Champ.zone("Entrée par la rue Lomprez, portail gris. Place n° 3 au fond à gauche, marquage jaune.", UITheme.CHAMP, 3)));
        description.espace(18);
        description.ajouter(UITheme.grille(3, 16, UITheme.champ("Hauteur maximale (m)", false, hauteurMax), blocPhotos, new JLabel()));
        description.espace(16);
        description.ajouter(noteCadenas("Les codes et le lieu des clés ne sont envoyés au conducteur qu'après paiement confirmé."));

        p.ajouter(carteBlanche(cles));
        p.espace(18);
        p.ajouter(carteBlanche(description));
        p.espace(18);
        p.ajouter(boutons("Précédent", () -> allerEtape(0), "Suivant : créneaux", () -> allerEtape(2)));
        return p;
    }

    // ---------- Étape 3 : créneaux ----------

    private JComponent etapeCreneaux() {
        Pile p = new Pile();
        p.ajouter(UITheme.titrePage("Quand ta place", "est-elle libre ?"));
        p.espace(8);
        p.ajouter(UITheme.texte("<html>Clique sur les cases pour ouvrir ou fermer un créneau. Au moins un créneau "
                + "<font color='#AC4C38'>*</font></html>", 15.5f, false, UITheme.TEXTE_DOUX));
        p.espace(20);

        Pile planning = new Pile();
        planning.ajouter(grille);
        planning.espace(16);
        Ligne legende = new Ligne(20);
        legende.ajouter(pointLegende(UITheme.LIME, "Ouvert"));
        legende.ajouter(pointLegende(UITheme.NOIR, "Déjà réservé"));
        legende.ajouter(pointLegende(UITheme.CHAMP, "Fermé"));
        planning.ajouter(legende);
        p.ajouter(carteBlanche(planning));
        p.espace(18);

        // Répétition + estimation des revenus
        JCheckBox recurrent = new JCheckBox();
        recurrent.setSelected(true);
        recurrent.setOpaque(false);
        recurrent.setIcon(new CaseACocher(false));
        recurrent.setSelectedIcon(new CaseACocher(true));
        Pile repetition = new Pile();
        repetition.ajouter(UITheme.texte("Répéter chaque semaine", 16.5f, true, UITheme.TEXTE));
        repetition.espace(2);
        repetition.ajouter(UITheme.texte("Créneau récurrent", 14.5f, false, UITheme.TEXTE_DOUX));
        Ligne l = new Ligne(10);
        l.ajouterEtire(repetition);
        l.ajouter(recurrent);
        Carte carteRepetition = new Carte(UITheme.BLANC).marge(20, 22);
        carteRepetition.add(l);

        resume.setFont(UITheme.texte(16, false));
        resume.setForeground(new Color(0xD8D9D3));
        Carte carteResume = new Carte(UITheme.NOIR).marge(18, 22);
        carteResume.add(resume);
        majResume();

        Ligne ligne = new Ligne(14).remplirHauteur();
        ligne.ajouterEtire(carteRepetition, 0.42);
        ligne.ajouterEtire(carteResume, 0.58);
        p.ajouter(ligne);
        p.espace(18);
        p.ajouter(boutons("Précédent", () -> allerEtape(1), "Suivant : vérification", () -> allerEtape(3)));
        return p;
    }

    /** « Ouvert 48 h par semaine · revenu possible jusqu'à 346 € par mois si tout est loué à 1,80 €/h » */
    private void majResume() {
        int heures = grille.heuresOuvertes();
        double tarifHoraire;
        try {
            tarifHoraire = Double.parseDouble((tarif.getText().isBlank() ? "1,80" : tarif.getText()).replace(',', '.'));
        } catch (NumberFormatException e) {
            tarifHoraire = 0;
        }
        long revenuMois = Math.round(heures * tarifHoraire * 4);
        String tarifTexte = String.format(java.util.Locale.FRANCE, "%.2f", tarifHoraire);
        resume.setText("<html>Ouvert <font color='#DCF247'><b>" + heures + " h</b></font> par semaine · revenu possible jusqu'à "
                + "<font color='#DCF247'><b>" + revenuMois + " € par mois</b></font> si tout est loué à " + tarifTexte + " €/h</html>");
    }

    // ---------- Étape 4 : vérification ----------

    private JComponent etapeVerification() {
        Pile p = new Pile();
        p.ajouter(UITheme.titrePage("Prouver que", "la place est à toi"));
        p.espace(8);
        p.ajouter(UITheme.texte("<html>Une seule fois. C'est ce qui rend l'appli sûre pour les conducteurs. "
                + "<font color='#AC4C38'>*</font> Document obligatoire</html>", 15.5f, false, UITheme.TEXTE_DOUX));
        p.espace(20);
        p.ajouter(UITheme.grille(3, 14,
                document("Pièce d'identité + selfie", "Reçu", Etiquette.Style.LIME,
                        "Carte d'identité ou passeport, avec une photo de toi pour vérifier que c'est bien toi.", false),
                document("Droit de louer la place", "À fournir", Etiquette.Style.CONTOUR,
                        "Propriétaire : taxe foncière ou acte. Locataire : bail + accord écrit du propriétaire ou du syndic.", true),
                document("Photo sur place, géolocalisée", "À faire", Etiquette.Style.CONTOUR_GRIS,
                        "À prendre avec l'appli mobile, sur place, numéro de place visible. Un QR code s'affiche pour continuer sur ton téléphone.", false)));
        p.espace(14);
        // deuxième rangée séparée : la carte RIB garde sa propre hauteur
        p.ajouter(UITheme.grille(3, 14,
                document("RIB pour tes gains", "À faire", Etiquette.Style.CONTOUR_GRIS,
                        "Pour recevoir tes revenus chaque semaine.", false), new JLabel(), new JLabel()));
        p.espace(16);
        Ligne securite = new Ligne(14);
        securite.ajouter(new JLabel(Icones.bouclier(20, UITheme.LIME)));
        securite.ajouter(UITheme.texte("Documents chiffrés, vus uniquement par l'administrateur, puis supprimés après vérification. "
                + "Réponse sous 24 h.", 15.5f, false, Color.WHITE));
        Carte barre = new Carte(UITheme.NOIR).rayon(24).marge(16, 22);
        barre.add(securite);
        p.ajouter(barre);
        p.espace(18);
        p.ajouter(boutons("Précédent", () -> allerEtape(2), "Envoyer pour vérification", () -> {
            if (GareoContext.getInstance().estInvite()) {
                // invité : on lui demande de se connecter ; ses saisies restent, il revient sur cette étape
                JOptionPane.showMessageDialog(this, "Connecte-toi ou crée ton compte pour envoyer ta place.\n"
                        + "Tes informations sont gardées : tu reviendras directement ici.", "Louer ma place", JOptionPane.INFORMATION_MESSAGE);
                GareoContext.getInstance().setEcranApresConnexion(Screen.ADD_PLACE);
                GareoContext.getInstance().setInscriptionDemandee(false);
                navigate.accept(Screen.AUTH);
                return;
            }
            JOptionPane.showMessageDialog(this, "Ta place est envoyée pour vérification. Réponse sous 24 h.",
                    "Louer ma place", JOptionPane.INFORMATION_MESSAGE);
            allerEtape(0);
            navigate.accept(Screen.LOUEUR);
        }));
        return p;
    }

    private JComponent document(String titre, String statut, Etiquette.Style style, String texte, boolean aDeposer) {
        Etiquette etiquette = new Etiquette(statut, style);
        Pile p = new Pile();
        Ligne haut = new Ligne(8);
        haut.ajouterEtire(UITheme.paragraphe("<b>" + titre + "</b> <font color='#AC4C38'>*</font>", 18, UITheme.TEXTE, 210));
        haut.ajouter(etiquette);
        p.ajouter(haut);
        p.espace(12);
        p.ajouter(UITheme.paragraphe(texte, 15, UITheme.TEXTE_DOUX, 300));
        Carte c = new Carte(UITheme.BLANC).marge(22, 20);
        if (aDeposer) {
            c.bord(UITheme.NOIR, 2f);
            p.espace(14);
            p.ajouterNaturel(new Bouton("Déposer un fichier", Bouton.Style.NOIR).marges(12, 18).taille(15.5f).action(() -> {
                JFileChooser choix = new JFileChooser();
                if (choix.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                    etiquette.setText("REÇU");
                    c.setBord(null);
                }
            }));
        }
        c.add(p);
        return c;
    }

    // ---------- Outils communs aux étapes ----------

    private static Pile entete(String fin, String gras) {
        Pile p = new Pile();
        p.ajouter(UITheme.titrePage(fin, gras));
        p.espace(8);
        p.ajouter(UITheme.mentionObligatoire("Champ obligatoire"));
        p.espace(20);
        return p;
    }

    private static Carte carteBlanche(JComponent contenu) {
        Carte c = new Carte(UITheme.BLANC).marge(24, 22);
        c.add(contenu);
        return c;
    }

    private static void hauteur(JComponent... champs) {
        for (JComponent c : champs) {
            c.setPreferredSize(new Dimension(100, 56));
        }
    }

    private JComponent boutons(String retour, Runnable actionRetour, String suite, Runnable actionSuite) {
        Ligne l = new Ligne(12);
        l.pousser();
        l.ajouter(new Bouton(retour, Bouton.Style.CONTOUR).marges(17, 24).taille(17).action(actionRetour));
        l.ajouter(new Bouton(suite, Bouton.Style.NOIR).marges(17, 28).taille(17).action(actionSuite));
        return l;
    }

    private static JComponent noteCadenas(String texte) {
        Ligne l = new Ligne(10);
        l.ajouter(new JLabel(Icones.cadenas(17, UITheme.TEXTE)));
        l.ajouter(UITheme.texte(texte, 15, false, UITheme.TEXTE_DOUX));
        return l;
    }

    private static JComponent pointLegende(Color couleur, String texte) {
        JLabel l = UITheme.texte(texte, 15, false, UITheme.TEXTE_DOUX);
        l.setIconTextGap(8);
        l.setIcon(new Icon() {
            public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = UITheme.lisse(g0);
                g.setColor(couleur);
                g.fillRoundRect(x, y, 16, 16, 5, 5);
                g.setColor(new Color(0xD5D6D0));
                g.drawRoundRect(x, y, 15, 15, 5, 5);
                g.dispose();
            }

            public int getIconWidth() { return 16; }

            public int getIconHeight() { return 16; }
        });
        return l;
    }

    /**
     * Grandes tuiles à choix unique (type de place, lieu des clés).
     * centre = texte centré (type de place) ; bordActif = bord de la tuile choisie (null = sans bord).
     */
    private static JComponent tuiles(String[][] textes, Color fondActif, Color fondInactif, Color bordActif, boolean centre) {
        JPanel grille = UITheme.grille(textes.length, 12);
        List<Carte> cartes = new ArrayList<>();
        for (int i = 0; i < textes.length; i++) {
            Pile p = new Pile();
            JLabel titre = UITheme.texte(textes[i][0], 16.5f, true, UITheme.TEXTE);
            JLabel sous = centre ? UITheme.texte(textes[i][1], 14.5f, false, UITheme.TEXTE)
                    : UITheme.paragraphe(textes[i][1], 15, UITheme.TEXTE, 260);
            if (centre) {
                p.ajouterCentre(titre);
                p.espace(4);
                p.ajouterCentre(sous);
            } else {
                p.ajouter(titre);
                p.espace(2);
                p.ajouter(sous);
            }
            Carte c = new Carte(i == 0 ? fondActif : fondInactif).rayon(22).marge(centre ? 24 : 16, 16);
            if (i == 0 && bordActif != null) {
                c.bord(bordActif, 2f);
            }
            c.add(p);
            cartes.add(c);
            int index = i;
            c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            c.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    for (int j = 0; j < cartes.size(); j++) {
                        cartes.get(j).setFond(j == index ? fondActif : fondInactif);
                        cartes.get(j).setBord(j == index ? bordActif : null);
                    }
                }
            });
            grille.add(c);
        }
        return grille;
    }

    /** Vignette de photo (hachurée) ou case « + » pour en ajouter une. */
    private static class Photo extends JComponent {
        private final String legende;

        Photo(String legende) {
            this.legende = legende;
            setPreferredSize(new Dimension(106, 84));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = UITheme.lisse(g0);
            int w = getWidth();
            int h = getHeight();
            if (legende == null) {
                g.setColor(UITheme.TEXTE);
                g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[]{5, 5}, 0));
                g.drawRoundRect(1, 1, w - 3, h - 3, 16, 16);
                Icones.plus(20, UITheme.TEXTE).paintIcon(this, g, w / 2 - 10, h / 2 - 10);
            } else {
                g.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, 16, 16));
                g.setColor(new Color(0xD8D9D3));
                g.fillRect(0, 0, w, h);
                g.setColor(new Color(0xCACBC5));
                g.setStroke(new BasicStroke(9));
                for (int i = -h; i < w + h; i += 22) {
                    g.drawLine(i, h, i + h, 0);
                }
                g.setColor(UITheme.TEXTE);
                g.setFont(UITheme.texte(13, true));
                g.drawString(legende, 8, h - 9);
            }
            g.dispose();
        }
    }

    /** Case à cocher noire. */
    private static class CaseACocher implements Icon {
        private final boolean cochee;

        CaseACocher(boolean cochee) {
            this.cochee = cochee;
        }

        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = UITheme.lisse(g0);
            if (cochee) {
                g.setColor(UITheme.NOIR);
                g.fillRoundRect(x, y, 26, 26, 6, 6);
                Icones.coche(20, Color.WHITE).paintIcon(c, g, x + 3, y + 3);
            } else {
                g.setColor(UITheme.NOIR);
                g.setStroke(new BasicStroke(2));
                g.drawRoundRect(x + 1, y + 1, 24, 24, 6, 6);
            }
            g.dispose();
        }

        public int getIconWidth() { return 26; }

        public int getIconHeight() { return 26; }
    }

    /**
     * Planning de la semaine : 7 jours × 8 tranches de 2 h (6 h à 22 h).
     * Un clic ouvre ou ferme une case ; les cases déjà réservées ne changent pas.
     */
    static class GrilleCreneaux extends JComponent {
        static final int FERME = 0, OUVERT = 1, RESERVE = 2;
        private static final String[] JOURS = {"Lun.", "Mar.", "Mer.", "Jeu.", "Ven.", "Sam.", "Dim."};
        private static final int HEURE_DEBUT = 6;
        private final int[][] cases = new int[8][7];
        private Runnable auChangement = () -> { };

        GrilleCreneaux() {
            // ouverture de démonstration : du lundi au vendredi 8 h-16 h, week-end 16 h-20 h
            for (int jour = 0; jour < 5; jour++) {
                for (int ligne = 1; ligne <= 4; ligne++) {
                    cases[ligne][jour] = OUVERT;
                }
            }
            for (int jour = 5; jour < 7; jour++) {
                cases[5][jour] = OUVERT;
                cases[6][jour] = OUVERT;
            }
            cases[2][4] = RESERVE; // vendredi 10 h
            cases[3][2] = RESERVE; // mercredi 12 h
            setPreferredSize(new Dimension(700, 34 + 8 * 51));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int[] c = caseSous(e.getX(), e.getY());
                    if (c != null && cases[c[0]][c[1]] != RESERVE) {
                        cases[c[0]][c[1]] = cases[c[0]][c[1]] == OUVERT ? FERME : OUVERT;
                        repaint();
                        auChangement.run();
                    }
                }
            });
        }

        void auChangement(Runnable r) {
            this.auChangement = r;
        }

        /** Heures ouvertes par semaine (les cases réservées sont ouvertes et déjà louées). */
        int heuresOuvertes() {
            int n = 0;
            for (int[] ligne : cases) {
                for (int etat : ligne) {
                    if (etat != FERME) {
                        n++;
                    }
                }
            }
            return n * 2;
        }

        private int largeurCase() {
            return (getWidth() - 70) / 7;
        }

        private int[] caseSous(int x, int y) {
            int col = (x - 70) / largeurCase();
            int ligne = (y - 34) / 51;
            if (x < 70 || y < 34 || col > 6 || ligne > 7) {
                return null;
            }
            return new int[]{ligne, col};
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = UITheme.lisse(g0);
            int lc = largeurCase();
            g.setFont(UITheme.texte(14, true));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(UITheme.LIBELLE);
            for (int j = 0; j < 7; j++) {
                int x = 70 + j * lc + (lc - fm.stringWidth(JOURS[j])) / 2;
                g.drawString(JOURS[j], x, 18);
            }
            for (int i = 0; i < 8; i++) {
                int y = 34 + i * 51;
                g.setColor(UITheme.LIBELLE);
                String h = String.format("%02d h", HEURE_DEBUT + 2 * i);
                g.drawString(h, 52 - fm.stringWidth(h), y + 24);
                for (int j = 0; j < 7; j++) {
                    int etat = cases[i][j];
                    g.setColor(etat == OUVERT ? UITheme.LIME : etat == RESERVE ? UITheme.NOIR : UITheme.CHAMP);
                    g.fillRoundRect(70 + j * lc + 4, y, lc - 8, 44, 14, 14);
                    if (etat == FERME) {
                        g.setColor(new Color(0xDCDDD7));
                        g.drawRoundRect(70 + j * lc + 4, y, lc - 9, 43, 14, 14);
                    }
                }
            }
            g.dispose();
        }
    }
}
