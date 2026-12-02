package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

/**
 * Accueil : page de présentation qui défile.
 *  1. vidéo en fond + formulaire de recherche (maquette p.1) ;
 *  2. scène animée : une voiture traverse les types de parkings pendant le défilement ;
 *  3. « Comment ça marche » (les trois cartes de la maquette) ;
 *  4. atouts de Garéo (tuiles qui réagissent au survol) ;
 *  5. « Loue ta place » avec une estimation de revenus interactive ;
 *  6. appel à l'action final.
 */
public class OnboardingView extends JPanel {
    private static final String[] TYPES = {"Voiture normale", "Voiture thermique", "Voiture électrique", "Camion"};
    private static final String[] CODES_TYPES = {"NORMALE", "THERMIQUE", "ELECTRIQUE", "CAMION"};
    private static final double[] TARIFS = {1.50, 1.80, 2.50};

    private final Consumer<Screen> navigate;
    private final Champ.Texte destination = Champ.texte("Ex : Gare de Valenciennes", UITheme.CHAMP);
    private final Champ.Texte date = Champ.texte("jj/mm/aaaa", UITheme.CHAMP)
            .obligatoire("Choisis une date")
            .regle(Champ.DATE, "Format jj/mm/aaaa");
    private final Champ.Texte heure = Champ.texte("hh:mm", UITheme.CHAMP)
            .obligatoire("Choisis une heure")
            .regle(Champ.HEURE, "Format hh:mm");
    private final JComboBox<String> duree = Champ.liste(UITheme.CHAMP, "1 h", "2 h", "3 h", "4 h", "6 h", "8 h", "12 h", "24 h");
    private final JComboBox<String> type = Champ.liste(UITheme.CHAMP, TYPES);

    private final JScrollPane defilement;
    private final JComponent sectionScene;

    // estimation des revenus (section « Loue ta place »)
    private int heuresLibres = 40;
    private int tarifChoisi = 1;
    private final JLabel heuresAffichees = new JLabel();
    private final JLabel revenuAffiche = new JLabel();

    public OnboardingView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout());

        sectionScene = sectionScene();
        Pile page = new Pile();
        page.ajouter(heros());
        page.ajouter(sectionScene);
        page.ajouter(new Page.Bande(sectionCartes(), UITheme.FOND, 80, 30));
        page.ajouter(new Page.Bande(sectionAtouts(), UITheme.FOND, 20, 50));
        page.ajouter(new Page.Bande(sectionLoueur(), UITheme.FOND, 10, 80));
        page.ajouter(sectionFinale());
        page.ajouter(piedDePage());
        defilement = Page.pleineLargeur(page, UITheme.FOND);
        add(defilement, BorderLayout.CENTER);
        majEstimation();
    }

    // ---------- 1. Vidéo + recherche ----------

    private JComponent heros() {
        Pile contenu = new Pile();
        contenu.ajouter(UITheme.surTitre("Parking entre particuliers et parkings publics", UITheme.LIME));
        contenu.espace(16);
        JLabel titre = new JLabel("<html>Ta place,<br><b>sans tourner en rond.</b></html>");
        titre.setFont(UITheme.titre(64, false));
        titre.setForeground(Color.WHITE);
        contenu.ajouter(titre);
        contenu.espace(20);
        contenu.ajouter(UITheme.paragraphe("Réserve une place libre près de ta destination, maintenant ou pour demain. "
                + "Seules les places compatibles avec ton véhicule s'affichent.", 17, new Color(0xEDEDE8), 470));
        contenu.espace(30);

        Ligne ligneRecherche = new Ligne(0);
        ligneRecherche.ajouterEtire(formulaire());
        ligneRecherche.ajouter(Box.createHorizontalStrut(110));
        contenu.ajouter(ligneRecherche);
        contenu.espace(14);
        contenu.ajouter(UITheme.texte("Sans compte, choisis simplement le type de véhicule. Une fois connecté, tu retrouves tes véhicules "
                + "enregistrés (et tu en ajoutes depuis ton compte). Le compte n'est demandé qu'au moment de réserver.",
                13, false, new Color(0xDADAD5)));
        contenu.espace(34);
        contenu.ajouterCentre(new IndicationDefilement(() -> defilerVers(sectionScene)));

        // fond animé : photos HD qui avancent lentement et se fondent, avec des traînées de lumière néon
        FondAnime fond = new FondAnime("as-designed/pro-hero.jpg", "photos/garage-empty-teal.jpg", "photos/garage-cars.jpg");
        fond.add(new Page.Bande(contenu, null, 64, 26), BorderLayout.CENTER);
        return fond;
    }

    private JComponent formulaire() {
        date.setText(LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        date.icone(Icones.calendrier(18, UITheme.TEXTE));
        heure.setText("14:00");
        heure.icone(Icones.horloge(18, UITheme.TEXTE));
        duree.setSelectedIndex(2);
        type.setSelectedIndex(java.util.Arrays.asList(CODES_TYPES).indexOf("ELECTRIQUE"));

        // colonnes proportionnelles aux largeurs de la maquette
        Ligne champs = new Ligne(8).alignerEnHaut(); // Date et Heure réservent une ligne d'erreur en dessous
        champs.ajouterEtire(UITheme.champ("Destination", true, destination), 2.4);
        champs.ajouterEtire(UITheme.champ("Date", true, date), 1.35);
        champs.ajouterEtire(UITheme.champ("Heure", true, heure), 1.0);
        champs.ajouterEtire(UITheme.champ("Durée", true, duree), 1.0);
        champs.ajouterEtire(UITheme.champ("Type de véhicule", true, type), 2.6);

        Bouton rechercher = new Bouton("Rechercher", Bouton.Style.NOIR).icone(Icones.loupe(17, UITheme.LIME)).marges(13, 22);
        rechercher.action(this::rechercher);

        Pile pile = new Pile();
        pile.ajouter(champs);
        pile.espace(10);
        pile.ajouter(rechercher);
        Carte carte = new Carte(UITheme.BLANC).marge(16, 12, 12, 12);
        carte.add(pile);
        return carte;
    }

    /** Lit le formulaire, mémorise la recherche et affiche les résultats. */
    private void rechercher() {
        if (!Champ.verifierTous(date, heure)) {
            return;
        }
        LocalDateTime debut;
        try {
            LocalDate jour = LocalDate.parse(date.getText().trim(), DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            LocalTime h = LocalTime.parse(heure.getText().trim());
            debut = jour.atTime(h);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Date (jj/mm/aaaa) ou heure (hh:mm) invalide.", "Recherche", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String lieu = destination.getText().isBlank() ? "Autour de moi" : destination.getText().trim();
        int heures = Integer.parseInt(((String) duree.getSelectedItem()).replace(" h", ""));
        GareoContext.getInstance().setRecherche(new GareoContext.Recherche(lieu, debut, heures, CODES_TYPES[type.getSelectedIndex()]));
        navigate.accept(Screen.SEARCH);
    }

    // ---------- 2. Scène animée ----------

    private JComponent sectionScene() {
        Pile p = new Pile();
        p.ajouter(UITheme.surTitre("Un trajet, toutes les places", UITheme.LIME));
        p.espace(14);
        JLabel titre = new JLabel("<html>Du parking souterrain<br><b>au stade, et jusque chez toi.</b></html>");
        titre.setFont(UITheme.titre(52, false));
        titre.setForeground(Color.WHITE);
        p.ajouter(titre);
        p.espace(14);
        p.ajouter(UITheme.paragraphe("Fais défiler la page : la voiture traverse les parkings que tu peux réserver avec Garéo, "
                + "jusqu'à la place qui t'attend.", 17, new Color(0xB9BAB4), 620));
        p.espace(40);
        p.ajouter(new SceneParcours());
        return new Page.Bande(p, UITheme.NOIR, 90, 90);
    }

    // ---------- 3. Comment ça marche ----------

    private JComponent sectionCartes() {
        Pile p = new Pile();
        p.ajouter(UITheme.surTitre("Comment ça marche", new Color(0x6B7A00)));
        p.espace(12);
        p.ajouter(UITheme.titrePage("Réserver n'a jamais été", "aussi simple."));
        p.espace(28);
        p.ajouter(UITheme.grille(3, 16,
                carte(Icones.loupe(20, UITheme.LIME), "Chercher",
                        "Zone, date, heure et véhicule : seules les places libres et compatibles s'affichent.", false),
                carte(Icones.carteBancaire(20, UITheme.LIME), "Réserver et payer",
                        "Prix = tarif horaire × durée. La place est bloquée pour toi pendant le paiement.", false),
                carte(Icones.plusCercle(20, UITheme.NOIR), "Tu as une place vide ?",
                        "Ajoute ton parking ou ta place, fixe ton tarif et tes créneaux.", true)));
        return p;
    }

    private JComponent carte(Icon icone, String titre, String texte, boolean sombre) {
        Pile p = new Pile();
        p.ajouterNaturel(UITheme.pastille(icone, 44, sombre ? UITheme.LIME : UITheme.NOIR, 12));
        p.espace(18);
        JLabel t = UITheme.titreSection(titre, 21);
        t.setForeground(sombre ? Color.WHITE : UITheme.TEXTE);
        p.ajouter(t);
        p.espace(10);
        p.ajouter(UITheme.paragraphe(texte, 14.5f, sombre ? new Color(0xD8D9D3) : UITheme.TEXTE_DOUX, 300));
        if (sombre) {
            p.espace(16);
            p.ajouterNaturel(new Bouton("Ajouter un parking", Bouton.Style.LIME).marges(10, 18)
                    .action(() -> navigate.accept(Screen.ADD_PLACE)));
        }
        Carte c = new Carte(sombre ? UITheme.NOIR : UITheme.BLANC).marge(22, 22, 30, 22);
        c.add(p);
        return c;
    }

    // ---------- 4. Atouts (tuiles au survol) ----------

    private JComponent sectionAtouts() {
        return UITheme.grille(4, 16,
                atout(Icones.voiture(22, UITheme.LIME), "Places compatibles",
                        "Normale, thermique, électrique ou camion : tu ne vois que les places faites pour ton véhicule."),
                atout(Icones.cadenas(22, UITheme.LIME), "Zéro double réservation",
                        "Ta place est verrouillée pendant le paiement : personne ne peut te la prendre."),
                atout(Icones.eclair(22, UITheme.LIME), "Recharge électrique",
                        "Repère en un coup d'œil les places avec borne pour recharger pendant que tu te gares."),
                atout(Icones.carteBancaire(22, UITheme.LIME), "Paiement en un clic",
                        "Le prix est calculé d'avance. Paiement refusé ? La place se libère aussitôt."));
    }

    /** Tuile blanche qui passe en noir au survol de la souris. */
    private JComponent atout(Icones.Icone icone, String titre, String texte) {
        JLabel t = UITheme.titreSection(titre, 19);
        JLabel d = UITheme.paragraphe(texte, 14.5f, UITheme.TEXTE_DOUX, 260);
        Pile p = new Pile();
        p.ajouterNaturel(UITheme.pastille(icone, 46, UITheme.NOIR, 14));
        p.espace(16);
        p.ajouter(t);
        p.espace(8);
        p.ajouter(d);
        Carte c = new Carte(UITheme.BLANC).marge(22, 22, 26, 22);
        c.add(p);
        c.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                survol(c, t, d, true);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                // la souris peut passer sur un élément de la tuile : on ne réagit que si elle en sort vraiment
                if (c.getMousePosition(true) == null) {
                    survol(c, t, d, false);
                }
            }
        });
        return c;
    }

    private static void survol(Carte c, JLabel titre, JLabel texte, boolean actif) {
        c.setFond(actif ? UITheme.NOIR : UITheme.BLANC);
        titre.setForeground(actif ? Color.WHITE : UITheme.TEXTE);
        texte.setForeground(actif ? new Color(0xD8D9D3) : UITheme.TEXTE_DOUX);
    }

    // ---------- 5. Loue ta place ----------

    private JComponent sectionLoueur() {
        Pile gauche = new Pile();
        gauche.ajouter(UITheme.surTitre("Pour les propriétaires", UITheme.LIME));
        gauche.espace(14);
        JLabel titre = new JLabel("<html>Ta place dort ?<br><font color='#DCF247'><b>Fais-la travailler.</b></font></html>");
        titre.setFont(UITheme.titre(48, false));
        titre.setForeground(Color.WHITE);
        gauche.ajouter(titre);
        gauche.espace(16);
        gauche.ajouter(UITheme.paragraphe("Particulier, hôtel, stade ou entreprise : propose ta place quand tu ne t'en sers pas, "
                + "fixe ton tarif et tes créneaux, et reçois tes revenus chaque semaine.", 16.5f, new Color(0xC9CAC4), 520));
        gauche.espace(26);
        Ligne boutons = new Ligne(12);
        boutons.ajouter(new Bouton("Ajouter un parking", Bouton.Style.LIME).marges(16, 24).taille(16)
                .action(() -> navigate.accept(Screen.ADD_PLACE)));
        boutons.ajouter(new Bouton("Espace pro : stades, hôtels", Bouton.Style.SOMBRE).marges(16, 24).taille(16)
                .action(() -> navigate.accept(Screen.PRO)));
        gauche.ajouter(boutons);

        Ligne l = new Ligne(40);
        l.ajouterEtire(gauche);
        l.ajouter(estimation());
        Carte c = new Carte(UITheme.NOIR).rayon(44).marge(44, 44);
        c.add(l);
        return c;
    }

    /** Petite calculatrice : heures libres × tarif × 4 semaines. */
    private JComponent estimation() {
        heuresAffichees.setFont(UITheme.titre(42, true));
        heuresAffichees.setForeground(Color.WHITE);
        heuresAffichees.setHorizontalAlignment(SwingConstants.CENTER);
        heuresAffichees.setPreferredSize(new Dimension(110, 54));
        Ligne heures = new Ligne(8);
        heures.ajouter(UITheme.boutonRond(false, () -> changerHeures(-4)));
        heures.ajouter(heuresAffichees);
        heures.ajouter(UITheme.boutonRond(true, () -> changerHeures(4)));

        Selecteur tarifs = new Selecteur(Bouton.Style.LIME, Bouton.Style.SOMBRE);
        Ligne ligneTarifs = new Ligne(8);
        for (double t : TARIFS) {
            ligneTarifs.ajouter(tarifs.ajouter(String.format(java.util.Locale.FRANCE, "%.2f €/h", t)).marges(10, 14).taille(14.5f));
        }
        tarifs.auChangement(i -> {
            tarifChoisi = i;
            majEstimation();
        });
        tarifs.choisir(tarifChoisi);

        revenuAffiche.setFont(UITheme.titre(52, true));
        revenuAffiche.setForeground(UITheme.LIME);

        Pile p = new Pile();
        p.ajouter(UITheme.texte("Heures libres par semaine", 14.5f, false, UITheme.TEXTE_SUR_NOIR));
        p.espace(8);
        p.ajouter(heures);
        p.espace(18);
        p.ajouter(UITheme.texte("Ton tarif", 14.5f, false, UITheme.TEXTE_SUR_NOIR));
        p.espace(8);
        p.ajouter(ligneTarifs);
        p.espace(20);
        p.ajouter(UITheme.texte("Revenu possible", 14.5f, false, UITheme.TEXTE_SUR_NOIR));
        p.ajouter(revenuAffiche);
        p.ajouter(UITheme.texte("par mois si tout est loué · estimation indicative", 13, false, UITheme.TEXTE_SUR_NOIR));
        Carte c = new Carte(UITheme.SOMBRE_CARTE).rayon(30).marge(26, 26).largeur(420);
        c.add(p);
        return c;
    }

    private void changerHeures(int delta) {
        heuresLibres = Math.max(4, Math.min(168, heuresLibres + delta));
        majEstimation();
    }

    private void majEstimation() {
        heuresAffichees.setText(heuresLibres + " h");
        long euros = Math.round(heuresLibres * TARIFS[tarifChoisi] * 4);
        revenuAffiche.setText("≈ " + euros + " €");
    }

    // ---------- 6. Appel à l'action + pied de page ----------

    private JComponent sectionFinale() {
        Pile p = new Pile();
        JLabel titre = new JLabel("<html><center>Prêt à te garer<br><b>sans tourner en rond ?</b></center></html>");
        titre.setFont(UITheme.titre(50, false));
        titre.setForeground(UITheme.NOIR);
        p.ajouterCentre(titre);
        p.espace(14);
        p.ajouterCentre(UITheme.texte("Réserve ta place maintenant ou pour demain, en moins d'une minute.", 17, false, new Color(0x2E3300)));
        p.espace(28);
        Ligne boutons = new Ligne(12);
        boutons.ajouter(new Bouton("Rechercher une place", Bouton.Style.NOIR).icone(Icones.loupe(17, UITheme.LIME))
                .marges(17, 26).taille(17).action(this::retourRecherche));
        boutons.ajouter(new Bouton("Créer un compte", Bouton.Style.CONTOUR).marges(17, 26).taille(17).action(() -> {
            GareoContext.getInstance().setInscriptionDemandee(true);
            navigate.accept(Screen.AUTH);
        }));
        p.ajouterCentre(boutons);
        return new Page.Bande(p, UITheme.LIME, 80, 80);
    }

    private JComponent piedDePage() {
        Ligne l = new Ligne(16);
        l.ajouter(GareoMainFrame.logo(Color.WHITE, this::retourRecherche));
        l.pousser();
        l.ajouter(UITheme.texte("© 2026 Garéo · Projet de TP Java · Valenciennes", 13.5f, false, UITheme.TEXTE_SUR_NOIR));
        return new Page.Bande(l, UITheme.NOIR, 26, 26);
    }

    /** Remonte en douceur jusqu'au formulaire de recherche et place le curseur dans « Destination ». */
    private void retourRecherche() {
        defilerVers(null);
        destination.requestFocusInWindow();
    }

    /** Défilement animé jusqu'à une section (null = haut de la page). */
    private void defilerVers(JComponent section) {
        JViewport vue = defilement.getViewport();
        int cible = section == null ? 0
                : SwingUtilities.convertPoint(section, 0, 0, vue.getView()).y;
        int max = Math.max(0, vue.getView().getHeight() - vue.getHeight());
        int arrivee = Math.max(0, Math.min(max, cible));
        int depart = vue.getViewPosition().y;
        long debut = System.currentTimeMillis();
        Timer t = new Timer(15, null);
        t.addActionListener(e -> {
            double p = Math.min(1, (System.currentTimeMillis() - debut) / 700.0);
            double lisse = 1 - Math.pow(1 - p, 3);
            vue.setViewPosition(new Point(0, (int) (depart + (arrivee - depart) * lisse)));
            if (p >= 1) {
                t.stop();
            }
        });
        t.start();
    }

    /** « Découvre comment ça marche » avec une flèche qui rebondit ; un clic fait défiler vers la scène. */
    private static class IndicationDefilement extends JComponent {
        private double phase = 0;
        private final Timer rebond = new Timer(40, e -> {
            phase += 0.12;
            repaint();
        });

        IndicationDefilement(Runnable action) {
            setPreferredSize(new Dimension(260, 58));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    action.run();
                }
            });
        }

        @Override
        public void addNotify() {
            super.addNotify();
            rebond.start();
        }

        @Override
        public void removeNotify() {
            rebond.stop();
            super.removeNotify();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = UITheme.lisse(g0);
            String texte = "Découvre comment ça marche";
            g.setFont(UITheme.texte(14, true));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(new Color(0xDADAD5));
            g.drawString(texte, (getWidth() - fm.stringWidth(texte)) / 2, 16);
            int y = 26 + (int) (Math.abs(Math.sin(phase)) * 8);
            Icones.chevronBas(22, UITheme.LIME).paintIcon(this, g, getWidth() / 2 - 11, y);
            g.dispose();
        }
    }
}
