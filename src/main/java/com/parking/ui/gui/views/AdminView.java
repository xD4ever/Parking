package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Administration : places à vérifier (maquette p.16). */
public class AdminView extends JPanel {

    record PlaceAVerifier(String place, String loueur, String adresse, String type, String tarif, String documents, boolean complet) {
    }

    private final List<PlaceAVerifier> enAttente = new ArrayList<>(List.of(
            new PlaceAVerifier("Place 4", "Malek Z.", "12 rue Lomprez", "Électrique", "2,40 €/h", "Identité · justificatif · photos", true),
            new PlaceAVerifier("Place C1", "Karim B.", "Zone d'activités Nord", "Camion", "3,00 €/h", "Identité · bail + accord", true),
            new PlaceAVerifier("Place 12", "Lina D.", "5 av. de Liège", "Standard", "1,60 €/h", "Photo manquante", false)));
    private int actives = 128;

    private final JPanel zoneChiffres = new JPanel(new BorderLayout());
    private final JPanel zoneTableau = new JPanel(new BorderLayout());

    public AdminView(Consumer<Screen> navigate) {
        setLayout(new BorderLayout());
        zoneChiffres.setOpaque(false);
        zoneTableau.setOpaque(false);

        Pile p = new Pile();
        p.ajouter(UITheme.titrePage("Places", "à vérifier"));
        p.espace(20);
        p.ajouter(zoneChiffres);
        p.espace(18);
        p.ajouter(zoneTableau);
        p.espace(18);
        p.ajouter(signalement());
        add(Page.defilante(p, UITheme.FOND, 30, 48), BorderLayout.CENTER);
        majAffichage();
    }

    private void majAffichage() {
        JPanel chiffres = UITheme.grille(4, 14,
                chiffre("En attente", String.valueOf(enAttente.size()), true),
                chiffre("Places actives", String.valueOf(actives), false),
                chiffre("Utilisateurs", "1 042", false),
                chiffre("Signalements", "2", false));
        zoneChiffres.removeAll();
        zoneChiffres.add(chiffres);

        Tableau t = new Tableau(new double[]{0.105, 0.09, 0.17, 0.095, 0.085, 0.22, 0.235}, true,
                "Place", "Loueur", "Adresse", "Type", "Tarif", "Documents", "Décision");
        for (PlaceAVerifier pl : enAttente) {
            JLabel documents = Tableau.cellule(pl.documents(), !pl.complet());
            if (!pl.complet()) {
                documents.setForeground(UITheme.ORANGE);
            }
            t.ajouterLigne(Tableau.cellule(pl.place(), true), Tableau.cellule(pl.loueur(), false),
                    Tableau.cellule(pl.adresse(), false), Tableau.cellule(pl.type(), false),
                    Tableau.cellule(pl.tarif(), false), documents, decision(pl));
        }
        if (enAttente.isEmpty()) {
            t.ajouterLigne(Tableau.cellule("Aucune place en attente de vérification.", false));
        }
        zoneTableau.removeAll();
        zoneTableau.add(t);
        revalidate();
        repaint();
    }

    /** Boutons « Valider / Refuser », ou « Demander la photo » si le dossier est incomplet. */
    private JComponent decision(PlaceAVerifier pl) {
        Ligne l = new Ligne(8);
        if (pl.complet()) {
            l.ajouter(new Bouton("Valider", Bouton.Style.LIME).marges(11, 16).taille(15).action(() -> {
                enAttente.remove(pl);
                actives++;
                majAffichage();
            }));
            l.ajouter(new Bouton("Refuser", Bouton.Style.CONTOUR).marges(11, 16).taille(15).action(() -> {
                enAttente.remove(pl);
                majAffichage();
            }));
        } else {
            l.ajouter(new Bouton("Demander la photo", Bouton.Style.CONTOUR).marges(11, 16).taille(15)
                    .action(() -> JOptionPane.showMessageDialog(this, "Demande envoyée à " + pl.loueur() + ".",
                            "Photo manquante", JOptionPane.INFORMATION_MESSAGE)));
        }
        return l;
    }

    private static JComponent chiffre(String libelle, String valeur, boolean sombre) {
        Pile p = new Pile();
        p.ajouter(UITheme.texte(libelle, 14.5f, false, sombre ? UITheme.TEXTE_SUR_NOIR : UITheme.TEXTE_DOUX));
        p.espace(8);
        JLabel v = new JLabel(valeur);
        v.setFont(UITheme.titre(38, true));
        v.setForeground(sombre ? UITheme.LIME : UITheme.TEXTE);
        p.ajouter(v);
        Carte c = new Carte(sombre ? UITheme.NOIR : UITheme.BLANC).marge(20, 20, 22, 20);
        c.add(p);
        return c;
    }

    private JComponent signalement() {
        Pile infos = new Pile();
        infos.ajouter(UITheme.titreSection("Utilisateur signalé", 20));
        infos.espace(4);
        infos.ajouter(UITheme.texte("j.dupont@exemple.fr · 3 annulations tardives en octobre", 15.5f, false, UITheme.TEXTE_DOUX));
        Ligne l = new Ligne(12);
        l.ajouterEtire(infos);
        l.ajouter(new Bouton("Voir le profil", Bouton.Style.CONTOUR).marges(13, 20).taille(15.5f)
                .action(() -> JOptionPane.showMessageDialog(this, "j.dupont@exemple.fr\nInscrit depuis mars 2026\n3 annulations tardives en octobre",
                        "Profil", JOptionPane.INFORMATION_MESSAGE)));
        l.ajouter(new Bouton("Supprimer l'utilisateur", Bouton.Style.NOIR).marges(13, 20).taille(15.5f).action(() -> {
            int choix = JOptionPane.showConfirmDialog(this, "Supprimer définitivement j.dupont@exemple.fr et toutes ses données ?",
                    "Supprimer l'utilisateur", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choix == JOptionPane.YES_OPTION) {
                JOptionPane.showMessageDialog(this, "Utilisateur supprimé.", "Administration", JOptionPane.INFORMATION_MESSAGE);
            }
        }));
        Carte c = new Carte(UITheme.BLANC).marge(20, 22);
        c.add(l);
        return c;
    }
}
