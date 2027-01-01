package com.parking.ui.gui.views;

import com.parking.modele.utilisateur.Utilisateur;
import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.function.Consumer;

/**
 * Connexion et création de compte (maquettes p.2 et p.3) : photo à gauche, formulaire à droite.
 * Les deux formulaires appellent l'API REST (/auth/connexion et /auth/inscription).
 */
public class AuthView extends JPanel implements Router.Rafraichissable {
    private final Consumer<Screen> navigate;
    private final PanneauPhoto photo = new PanneauPhoto("photos/garage-empty-teal.jpg", 40, true);
    private final JPanel droite = new JPanel(new GridBagLayout());
    private final JLabel titrePhoto = new JLabel();
    private final JLabel textePhoto = new JLabel();
    private final Ligne haut = new Ligne(14);

    public AuthView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new GridLayout(1, 2));

        // ----- Partie gauche : photo, (bouton retour), logo et accroche -----
        haut.setBorder(new EmptyBorder(36, 45, 0, 0));
        setRetour(null);
        photo.add(haut, BorderLayout.NORTH);
        titrePhoto.setFont(UITheme.titre(54, false));
        titrePhoto.setForeground(Color.WHITE);
        textePhoto.setFont(UITheme.texte(17, false));
        textePhoto.setForeground(new Color(0xE6E6E1));
        Pile accroche = new Pile();
        accroche.ajouter(titrePhoto);
        accroche.espace(14);
        accroche.ajouter(textePhoto);
        accroche.setBorder(new EmptyBorder(0, 45, 40, 45));
        photo.add(accroche, BorderLayout.SOUTH);
        add(photo);

        // ----- Partie droite : formulaire centré -----
        droite.setBackground(UITheme.FOND);
        add(droite);
        afficherConnexion();
    }

    /** Place le bouton retour (fourni par la fenêtre) avant le logo ; null = pas de bouton. */
    public void setRetour(JComponent bouton) {
        haut.removeAll();
        if (bouton != null) {
            haut.ajouter(bouton);
        }
        haut.ajouter(GareoMainFrame.logo(Color.WHITE, () -> navigate.accept(Screen.HOME)));
        haut.revalidate();
        haut.repaint();
    }

    @Override
    public void rafraichir() {
        if (GareoContext.getInstance().isInscriptionDemandee()) {
            afficherInscription();
        } else {
            afficherConnexion();
        }
    }

    // ---------- Connexion ----------

    public void afficherConnexion() {
        photo.setPhoto("photos/garage-empty-teal.jpg");
        titrePhoto.setText("<html>Content de<br><font color='#DCF247'><b>te revoir.</b></font></html>");
        textePhoto.setText("<html><div style='width:430px'>Retrouve tes réservations, tes véhicules et, si tu loues ta place, tes revenus.</div></html>");

        Champ.Texte email = Champ.texte("nouveau@exemple.fr", UITheme.BLANC)
                .obligatoire("Saisis ton adresse email")
                .regle(Champ.EMAIL, "Adresse email invalide (ex : nom@exemple.fr)");
        Champ.MotDePasse motDePasse = Champ.motDePasse(UITheme.BLANC).obligatoire("Saisis ton mot de passe");
        email.setPreferredSize(new Dimension(180, 58));
        motDePasse.setPreferredSize(new Dimension(180, 58));

        Pile f = new Pile();
        f.ajouterNaturel(onglets(false));
        f.espace(30);
        f.ajouter(UITheme.titreSection("Connexion", 36));
        f.espace(8);
        f.ajouter(UITheme.mentionObligatoire("Champ obligatoire"));
        f.espace(24);
        f.ajouter(UITheme.champ("Email", true, email));
        f.espace(18);
        f.ajouter(UITheme.champ("Mot de passe", true, motDePasse));
        f.espace(12);
        f.ajouterDroite(UITheme.lien("Mot de passe oublié ?", 14, UITheme.TEXTE, () -> JOptionPane.showMessageDialog(this,
                "La réinitialisation du mot de passe arrive bientôt.", "Mot de passe oublié", JOptionPane.INFORMATION_MESSAGE)));
        f.espace(20);
        Bouton connecter = new Bouton("Se connecter", Bouton.Style.NOIR).marges(18, 22).taille(17);
        connecter.action(() -> {
            if (Champ.verifierTous(email, motDePasse)) {
                seConnecter(email.getText().trim(), motDePasse.valeur());
            }
        });
        motDePasse.addActionListener(e -> connecter.doClick());
        f.ajouter(connecter);
        f.espace(18);
        f.ajouterCentre(UITheme.lien("Continuer sans compte", 15, UITheme.TEXTE, this::continuerSansCompte));
        afficherFormulaire(f, 490);
    }

    private void seConnecter(String email, String motDePasse) {
        try {
            Utilisateur u = GareoContext.getInstance().getApi().connexion(email, motDePasse);
            GareoContext.getInstance().setUtilisateur(u);
            allerApresConnexion("ADMIN".equals(u.getRole()) ? Screen.ADMIN : Screen.HOME);
        } catch (ApiClient.ErreurApi ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Connexion impossible", JOptionPane.WARNING_MESSAGE);
        }
    }

    /** Après connexion : retour sur l'écran que l'invité voulait ouvrir, sinon parDefaut. */
    private void allerApresConnexion(Screen parDefaut) {
        Screen cible = GareoContext.getInstance().getEcranApresConnexion();
        GareoContext.getInstance().setEcranApresConnexion(null);
        navigate.accept(cible != null ? cible : parDefaut);
    }

    /** L'invité renonce : il retourne sur la page de la place s'il venait de là, sinon à l'accueil. */
    private void continuerSansCompte() {
        Screen cible = GareoContext.getInstance().getEcranApresConnexion();
        GareoContext.getInstance().setEcranApresConnexion(null);
        boolean accessibleSansCompte = cible != null && !cible.compteRequis();
        navigate.accept(accessibleSansCompte ? cible : Screen.HOME);
    }

    // ---------- Inscription ----------

    public void afficherInscription() {
        photo.setPhoto("photos/garage-cars.jpg");
        titrePhoto.setText("<html>Un seul compte,<br><font color='#DCF247'><b>deux usages.</b></font></html>");
        textePhoto.setText("<html><div style='width:430px'>Te garer en quelques clics et, si tu veux, louer ta place quand tu ne l'utilises pas.</div></html>");

        Champ.Texte prenom = Champ.texte("Malek", UITheme.BLANC)
                .obligatoire("Saisis ton prénom")
                .regle(Champ.NOM, "Lettres, espaces, tirets et apostrophes uniquement");
        Champ.Texte nom = Champ.texte("Zouch", UITheme.BLANC)
                .obligatoire("Saisis ton nom")
                .regle(Champ.NOM, "Lettres, espaces, tirets et apostrophes uniquement");
        Champ.Texte email = Champ.texte("malek@exemple.fr", UITheme.BLANC)
                .obligatoire("Saisis ton adresse email")
                .regle(Champ.EMAIL, "Adresse email invalide (ex : nom@exemple.fr)");
        Champ.Texte telephone = Champ.texte("06 12 34 56 78", UITheme.BLANC)
                .obligatoire("Saisis ton numéro de téléphone")
                .regle(Champ.TELEPHONE, "Numéro invalide (ex : 06 12 34 56 78)");
        Champ.MotDePasse motDePasse = Champ.motDePasse(UITheme.BLANC)
                .obligatoire("Choisis un mot de passe");
        // même règle que l'API : 16 caractères, minuscule, majuscule, caractère spécial (un message par exigence)
        for (com.parking.securite.RegleMotDePasse.Exigence e : com.parking.securite.RegleMotDePasse.EXIGENCES) {
            motDePasse.regle(e.test(), e.message());
        }
        motDePasse.setToolTipText(com.parking.securite.RegleMotDePasse.DESCRIPTION);
        Champ.MotDePasse confirmation = Champ.motDePasse(UITheme.BLANC)
                .obligatoire("Confirme ton mot de passe");
        JLabel verification = new JLabel(" ");
        verification.setFont(UITheme.texte(14, true));

        // Indique en direct si les deux mots de passe sont identiques
        DocumentListener ecoute = new DocumentListener() {
            private void maj() {
                String a = motDePasse.valeur();
                String b = confirmation.valeur();
                if (b.isEmpty()) {
                    verification.setIcon(null);
                    verification.setText(" ");
                } else if (a.equals(b)) {
                    verification.setIcon(Icones.coche(15, UITheme.VERT));
                    verification.setForeground(UITheme.VERT);
                    verification.setText("Les deux mots de passe sont identiques");
                } else {
                    verification.setIcon(null);
                    verification.setForeground(UITheme.ROUGE);
                    verification.setText("Les deux mots de passe sont différents");
                }
            }

            public void insertUpdate(DocumentEvent e) { maj(); }
            public void removeUpdate(DocumentEvent e) { maj(); }
            public void changedUpdate(DocumentEvent e) { maj(); }
        };
        motDePasse.getDocument().addDocumentListener(ecoute);
        confirmation.getDocument().addDocumentListener(ecoute);
        verification.setIconTextGap(8);

        Pile f = new Pile();
        f.ajouterNaturel(onglets(true));
        f.espace(26);
        f.ajouter(UITheme.titreSection("Créer un compte", 34));
        f.espace(8);
        f.ajouter(UITheme.mentionObligatoire("Champ obligatoire"));
        f.espace(20);
        f.ajouter(UITheme.grille(2, 16,
                UITheme.champ("Prénom", true, prenom), UITheme.champ("Nom", true, nom),
                UITheme.champ("Email", true, email), UITheme.champ("Téléphone", true, telephone),
                UITheme.champ("Mot de passe", true, motDePasse), UITheme.champ("Confirmer le mot de passe", true, confirmation)));
        f.espace(4);
        f.ajouter(UITheme.texte("Mot de passe : " + com.parking.securite.RegleMotDePasse.DESCRIPTION + ".",
                13.5f, false, UITheme.TEXTE_DOUX));
        f.espace(8);
        f.ajouter(verification);
        f.espace(14);
        Bouton creer = new Bouton("Créer mon compte", Bouton.Style.NOIR).marges(18, 22).taille(17);
        creer.action(() -> {
            if (!Champ.verifierTous(prenom, nom, email, telephone, motDePasse, confirmation)) {
                return;
            }
            if (!motDePasse.valeur().equals(confirmation.valeur())) {
                JOptionPane.showMessageDialog(this, "Les deux mots de passe sont différents.", "Inscription impossible", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                Utilisateur u = GareoContext.getInstance().getApi().inscription(prenom.getText().trim(), nom.getText().trim(),
                        email.getText().trim(), telephone.getText().trim(), motDePasse.valeur());
                GareoContext.getInstance().setUtilisateur(u);
                // nouveau compte : il faut un véhicule pour réserver, d'où le profil par défaut
                allerApresConnexion(Screen.PROFILE);
            } catch (ApiClient.ErreurApi ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Inscription impossible", JOptionPane.WARNING_MESSAGE);
            }
        });
        f.ajouter(creer);
        f.espace(16);
        Ligne deja = new Ligne(6);
        deja.ajouter(UITheme.texte("Déjà inscrit ?", 15, false, UITheme.TEXTE_DOUX));
        deja.ajouter(UITheme.lien("Se connecter", 15, UITheme.TEXTE, this::afficherConnexion));
        f.ajouterCentre(deja);
        afficherFormulaire(f, 580);
    }

    // ---------- Outils ----------

    /** Les deux onglets « Se connecter / Créer un compte » dans une pilule blanche. */
    private JComponent onglets(boolean inscription) {
        Bouton connexion = new Bouton("Se connecter", inscription ? Bouton.Style.TEXTE : Bouton.Style.NOIR).marges(11, 20).taille(15.5f);
        Bouton creation = new Bouton("Créer un compte", inscription ? Bouton.Style.NOIR : Bouton.Style.TEXTE).marges(11, 20).taille(15.5f);
        if (inscription) {
            connexion.setForeground(UITheme.TEXTE_DOUX);
        } else {
            creation.setForeground(UITheme.TEXTE_DOUX);
        }
        connexion.action(this::afficherConnexion);
        creation.action(this::afficherInscription);
        Ligne l = new Ligne(4);
        l.ajouter(connexion);
        l.ajouter(creation);
        Carte pilule = new Carte(UITheme.BLANC).rayon(60).marge(5, 5);
        pilule.add(l);
        return pilule;
    }

    private void afficherFormulaire(JComponent formulaire, int largeur) {
        droite.removeAll();
        Carte cadre = new Carte(null).largeur(largeur);
        cadre.add(formulaire);
        droite.add(cadre);
        droite.revalidate();
        droite.repaint();
    }
}
