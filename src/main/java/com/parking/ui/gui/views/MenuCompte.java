package com.parking.ui.gui.views;

import com.parking.modele.utilisateur.Utilisateur;
import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/** Menu du compte à gauche des pages « Profil et véhicules » et « Espace loueur ». */
public class MenuCompte extends Carte {

    public MenuCompte(Consumer<Screen> navigate, Screen actif) {
        super(UITheme.BLANC);
        marge(20, 20, 26, 20);
        largeur(285);

        Utilisateur u = GareoContext.getInstance().getUtilisateur();
        String initiales = u == null ? "MZ" : GareoContext.initiales(u);
        String role = u == null ? "Conducteur et loueur" : libelleRole(u.getRole());

        Pile contenu = new Pile();
        Ligne identite = new Ligne(14);
        identite.ajouter(UITheme.avatar(initiales, 54, UITheme.NOIR, UITheme.LIME, false));
        Pile noms = new Pile();
        noms.ajouter(UITheme.texte(GareoContext.getInstance().nomAffiche(), 18, true, UITheme.TEXTE));
        noms.espace(2);
        noms.ajouter(UITheme.texte(role, 14, false, UITheme.TEXTE_DOUX));
        identite.ajouter(noms);
        contenu.ajouter(identite);
        contenu.espace(18);

        contenu.ajouter(element("Profil et véhicules", actif == Screen.PROFILE, () -> navigate.accept(Screen.PROFILE)));
        contenu.espace(4);
        contenu.ajouter(element("Espace loueur", actif == Screen.LOUEUR, () -> navigate.accept(Screen.LOUEUR)));
        contenu.espace(4);
        contenu.ajouter(element("Espace pro", false, () -> navigate.accept(Screen.PRO)));
        contenu.espace(4);
        contenu.ajouter(element("Moyens de paiement", false, () -> JOptionPane.showMessageDialog(this,
                "Carte •••• 4242 (par défaut).\nL'ajout d'un moyen de paiement arrive bientôt.",
                "Moyens de paiement", JOptionPane.INFORMATION_MESSAGE)));
        if (u != null && "ADMIN".equals(u.getRole())) {
            contenu.espace(4);
            contenu.ajouter(element("Administration", false, () -> navigate.accept(Screen.ADMIN)));
        }
        contenu.espace(4);
        Bouton sortir = element("Se déconnecter", false, () -> {
            GareoContext.getInstance().deconnecter();
            navigate.accept(Screen.HOME);
        });
        sortir.setForeground(UITheme.TEXTE_DOUX);
        contenu.ajouter(sortir);
        add(contenu, BorderLayout.NORTH);
    }

    private static Bouton element(String texte, boolean actif, Runnable action) {
        Bouton b = new Bouton(texte, actif ? Bouton.Style.NOIR : Bouton.Style.TEXTE)
                .rayon(14).marges(13, 14).taille(15.5f).action(action);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        return b;
    }

    private static String libelleRole(String role) {
        switch (role) {
            case "LOUEUR":
                return "Conducteur et loueur";
            case "ADMIN":
                return "Administrateur";
            default:
                return "Conducteur";
        }
    }
}
