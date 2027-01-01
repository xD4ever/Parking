package com.parking.ui.gui;

import com.parking.modele.utilisateur.Utilisateur;
import com.parking.ui.gui.Router.Screen;
import com.parking.ui.gui.views.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Map;

/**
 * Fenêtre principale : un en-tête noir (qui change selon l'écran), un lien « ‹ page précédente »
 * et les écrans empilés (CardLayout).
 */
public class GareoMainFrame extends JFrame {
    private static final int HISTORIQUE_MAX = 30;

    private final CardLayout cartes = new CardLayout();
    private final JPanel contenu = new JPanel(cartes);
    private final JPanel entete = new JPanel(new BorderLayout());
    private final JPanel bandeauRetour = new JPanel(new BorderLayout());
    private final Map<Screen, JComponent> ecrans = new EnumMap<>(Screen.class);
    /** Écrans visités, le plus récent en haut de la pile (comme le bouton « précédent » d'un navigateur). */
    private final Deque<Screen> historique = new ArrayDeque<>();
    private Screen courant = null;
    /** Page affichée à un invité sur un écran réservé aux utilisateurs connectés. */
    private static final String CARTE_INVITE = "INVITE";
    private final InviteView invite = new InviteView(this::show);

    public GareoMainFrame() {
        UITheme.apply();
        setTitle("Garéo — Ta place, sans tourner en rond");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 700));
        setSize(1440, 900);
        setLocationRelativeTo(null);
        setIconImages(java.util.List.of(icone(16), icone(32), icone(48), icone(64), icone(128)));

        enregistrer(Screen.HOME, new OnboardingView(this::show));
        enregistrer(Screen.AUTH, new AuthView(this::show));
        enregistrer(Screen.PROFILE, new VehiculesView(this::show));
        enregistrer(Screen.SEARCH, new RecherchePlacesView(this::show));
        enregistrer(Screen.DETAIL, new PlaceDetailView(this::show));
        enregistrer(Screen.RESERVATIONS, new ReservationsView(this::show));
        enregistrer(Screen.LIVE, new LiveTrackingView(this::show));
        enregistrer(Screen.ADD_PLACE, new LouerPlaceView(this::show));
        enregistrer(Screen.LOUEUR, new EspaceLoueurView(this::show));
        enregistrer(Screen.PRO, new ProSpaceView(this::show));
        enregistrer(Screen.EVENTS, new EvenementView(this::show));
        enregistrer(Screen.ADMIN, new AdminView(this::show, AdminView.Section.PLACES));
        enregistrer(Screen.ADMIN_USERS, new AdminView(this::show, AdminView.Section.UTILISATEURS));
        enregistrer(Screen.ADMIN_RESERVATIONS, new AdminView(this::show, AdminView.Section.RESERVATIONS));
        enregistrer(Screen.FUTURE, new VisionFutureView(this::show));
        contenu.add(invite, CARTE_INVITE);

        entete.setBackground(UITheme.NOIR);
        JPanel centre = new JPanel(new BorderLayout());
        centre.add(bandeauRetour, BorderLayout.NORTH);
        centre.add(contenu, BorderLayout.CENTER);
        setLayout(new BorderLayout());
        add(entete, BorderLayout.NORTH);
        add(centre, BorderLayout.CENTER);
        show(Screen.HOME);
    }

    private void enregistrer(Screen ecran, JComponent vue) {
        ecrans.put(ecran, vue);
        contenu.add(vue, ecran.name());
    }

    /**
     * Affiche un écran et mémorise celui qu'on quitte.
     * La page de connexion n'est pas mémorisée : après s'être connecté, « retour » ne ramène pas au formulaire.
     */
    public void show(Screen ecran) {
        if (courant != null && courant != ecran && courant != Screen.AUTH) {
            historique.push(courant);
            if (historique.size() > HISTORIQUE_MAX) {
                historique.removeLast();
            }
        }
        afficher(ecran);
    }

    /** Revient à l'écran précédent (lien « ‹ ... » en haut des pages). */
    public void retour() {
        if (!historique.isEmpty()) {
            afficher(historique.pop());
        }
    }

    /** Vide l'historique (utilisé pour les captures d'écran de contrôle). */
    public void viderHistorique() {
        historique.clear();
    }

    /** Met à jour l'en-tête et le lien retour, rafraîchit l'écran s'il le demande, puis l'affiche. */
    private void afficher(Screen ecran) {
        courant = ecran;
        construireEntete(ecran);
        construireBandeauRetour(ecran);
        if (ecran.compteRequis() && GareoContext.getInstance().estInvite()) {
            // invité : pas de fausses données, une invitation à se connecter (retour ici ensuite)
            invite.configurer(ecran);
            cartes.show(contenu, CARTE_INVITE);
            getContentPane().revalidate();
            getContentPane().repaint();
            return;
        }
        JComponent vue = ecrans.get(ecran);
        if (vue instanceof Router.Rafraichissable) {
            ((Router.Rafraichissable) vue).rafraichir();
        }
        if (vue instanceof AuthView) {
            // la page de connexion n'a pas d'en-tête : le lien se place sur la photo, à côté du logo
            ((AuthView) vue).setRetour(historique.isEmpty() ? null : lienRetour(Color.WHITE));
        }
        cartes.show(contenu, ecran.name());
        getContentPane().revalidate();
        getContentPane().repaint();
    }

    // ---------- Lien retour ----------

    /** « ‹ Nom de la page précédente » */
    private JComponent lienRetour(Color couleur) {
        Bouton b = new Bouton(historique.peek().titre, Bouton.Style.TEXTE)
                .icone(Icones.chevronGauche(15, couleur)).marges(6, 0).taille(15.5f);
        b.setForeground(couleur);
        ((Icones.Icone) b.getIcon()).couleur(couleur); // flèche de la même couleur que le texte
        b.setToolTipText("Revenir à la page précédente");
        b.action(this::retour);
        return b;
    }

    /** Fine bande en haut de l'écran, de la couleur du haut de la page, avec le lien retour. */
    private void construireBandeauRetour(Screen ecran) {
        bandeauRetour.removeAll();
        boolean afficher = !historique.isEmpty() && ecran != Screen.AUTH;
        if (afficher) {
            Color fond;
            switch (ecran) {
                case SEARCH:
                    fond = UITheme.BLANC;  // la barre des critères est blanche
                    break;
                case HOME:
                case PRO:
                case EVENTS:
                case FUTURE:
                    fond = UITheme.NOIR;   // bandeau photo ou page sombre
                    break;
                default:
                    fond = UITheme.FOND;
            }
            Ligne l = new Ligne(0);
            l.ajouter(lienRetour(fond.equals(UITheme.NOIR) ? new Color(0xDADAD5) : UITheme.TEXTE));
            bandeauRetour.add(new Page.Bande(l, fond, 8, 0), BorderLayout.CENTER);
        }
        bandeauRetour.setVisible(afficher);
    }

    public Screen ecranCourant() {
        return courant;
    }

    /** Accès direct à une vue (utilisé pour les captures d'écran de contrôle). */
    public JComponent vue(Screen ecran) {
        return ecrans.get(ecran);
    }

    // ---------- En-tête ----------

    private void construireEntete(Screen ecran) {
        entete.removeAll();
        entete.setVisible(ecran.entete != Router.Entete.AUCUN);
        if (ecran.entete == Router.Entete.AUCUN) {
            return;
        }
        Ligne gauche = new Ligne(26);
        gauche.ajouter(logo(Color.WHITE, () -> show(Screen.HOME)));
        Ligne droite = new Ligne(12);

        switch (ecran.entete) {
            case PRO:
                gauche.ajouter(new Etiquette("Espace pro", Etiquette.Style.LIME));
                boolean tableauDeBord = ecran == Screen.EVENTS;
                gauche.ajouter(onglet(Icones.maison(18, Color.WHITE), tableauDeBord ? "Tableau de bord" : "Accueil", ecran, Screen.PRO));
                gauche.ajouter(onglet(Icones.calendrier(18, Color.WHITE), "Événements", ecran, Screen.EVENTS));
                gauche.ajouter(onglet(Icones.plusCercle(18, Color.WHITE), "Ajouter des places", ecran, Screen.ADD_PLACE));
                if (tableauDeBord) {
                    droite.ajouter(UITheme.texte("Stade Nord", 15, true, new Color(0xDADAD5)));
                } else {
                    ajouterCompte(droite, false);
                }
                break;
            case ADMIN:
                gauche.ajouter(new Etiquette("Administration", Etiquette.Style.LIME));
                gauche.ajouter(onglet(null, "Places à vérifier", ecran, Screen.ADMIN));
                gauche.ajouter(onglet(null, "Utilisateurs", ecran, Screen.ADMIN_USERS));
                gauche.ajouter(onglet(null, "Réservations", ecran, Screen.ADMIN_RESERVATIONS));
                Bouton sortir = new Bouton("Se déconnecter", Bouton.Style.TEXTE).taille(15);
                sortir.setForeground(new Color(0xDADAD5));
                sortir.action(this::deconnecter);
                droite.ajouter(sortir);
                break;
            default:
                gauche.ajouter(onglet(Icones.maison(18, Color.WHITE), "Accueil", ecran, Screen.HOME));
                gauche.ajouter(onglet(Icones.calendrier(18, Color.WHITE), "Mes réservations", ecran, Screen.RESERVATIONS));
                gauche.ajouter(onglet(Icones.plusCercle(18, Color.WHITE), "Ajouter un parking", ecran, Screen.ADD_PLACE));
                ajouterCompte(droite, ecran == Screen.PROFILE || ecran == Screen.LOUEUR);
        }

        JPanel barre = new JPanel(new BorderLayout());
        barre.setOpaque(false);
        barre.add(gauche, BorderLayout.WEST);
        barre.add(droite, BorderLayout.EAST);
        Page.Bande bande = new Page.Bande(barre, UITheme.NOIR, 13, 13);
        entete.add(bande, BorderLayout.CENTER);
        entete.revalidate();
        entete.repaint();
    }

    /** À droite : « Se connecter / Créer un compte » ou « Compte » + initiales. */
    private void ajouterCompte(Ligne droite, boolean anneau) {
        Utilisateur u = GareoContext.getInstance().getUtilisateur();
        if (u == null) {
            droite.ajouter(new Bouton("Se connecter", Bouton.Style.SOMBRE).marges(10, 18)
                    .action(() -> ouvrirAuth(false)));
            droite.ajouter(new Bouton("Créer un compte", Bouton.Style.LIME).marges(10, 18)
                    .action(() -> ouvrirAuth(true)));
            return;
        }
        JLabel compte = UITheme.texte("Compte", 15, true, Color.WHITE);
        JComponent avatar = UITheme.avatar(GareoContext.initiales(u), anneau ? 52 : 44, UITheme.LIME, UITheme.NOIR, anneau);
        Ligne bloc = new Ligne(10);
        bloc.ajouter(compte);
        bloc.ajouter(avatar);
        bloc.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bloc.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                show("ADMIN".equals(u.getRole()) ? Screen.ADMIN : Screen.PROFILE);
            }
        });
        droite.ajouter(bloc);
    }

    private JComponent onglet(Icon icone, String texte, Screen ecranCourant, Screen cible) {
        boolean actif = texte.equals(ecranCourant.ongletActif);
        JLabel l = new JLabel(texte, icone, SwingConstants.LEFT);
        l.setIconTextGap(9);
        l.setFont(UITheme.texte(15, true));
        l.setForeground(actif ? Color.WHITE : new Color(0xDADAD5));
        l.setBorder(actif
                ? BorderFactory.createCompoundBorder(new EmptyBorder(6, 0, 0, 0), BorderFactory.createMatteBorder(0, 0, 2, 0, UITheme.LIME))
                : new EmptyBorder(6, 0, 2, 0));
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        l.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                show(cible);
            }
        });
        return l;
    }

    /** Icône de la fenêtre et de la barre des tâches : le carré lime du logo (même dessin que packaging/gareo.ico). */
    private static Image icone(int taille) {
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(taille, taille, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = UITheme.lisse(image.getGraphics());
        g.setColor(UITheme.LIME);
        g.fillRoundRect(0, 0, taille, taille, taille * 12 / 20, taille * 12 / 20);
        g.setColor(UITheme.NOIR);
        g.setFont(UITheme.texte(taille * 0.62f, true));
        FontMetrics fm = g.getFontMetrics();
        g.drawString("P", (taille - fm.stringWidth("P")) / 2f, (taille + fm.getAscent() - fm.getDescent()) / 2f);
        g.dispose();
        return image;
    }

    /** Logo « P Garéo ». */
    public static JComponent logo(Color couleurTexte, Runnable action) {
        Ligne l = new Ligne(11);
        JComponent carre = new JComponent() {
            {
                setPreferredSize(new Dimension(40, 40));
            }

            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = UITheme.lisse(g0);
                g.setColor(UITheme.LIME);
                g.fillRoundRect(0, 0, 40, 40, 12, 12);
                g.setColor(UITheme.NOIR);
                g.setFont(UITheme.texte(20, true));
                FontMetrics fm = g.getFontMetrics();
                g.drawString("P", (40 - fm.stringWidth("P")) / 2, (40 + fm.getAscent() - fm.getDescent()) / 2);
                g.dispose();
            }
        };
        l.ajouter(carre);
        l.ajouter(UITheme.texte("Garéo", 21, true, couleurTexte));
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        l.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                action.run();
            }
        });
        return l;
    }

    private void ouvrirAuth(boolean inscription) {
        GareoContext.getInstance().setInscriptionDemandee(inscription);
        show(Screen.AUTH);
    }

    private void deconnecter() {
        GareoContext.getInstance().deconnecter();
        show(Screen.HOME);
    }
}
