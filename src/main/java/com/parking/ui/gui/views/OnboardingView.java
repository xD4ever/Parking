package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import com.parking.ui.gui.Router.Screen;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

/** Accueil (maquette p.1) : grande photo, formulaire de recherche, trois cartes explicatives. */
public class OnboardingView extends JPanel {
    private static final String[] TYPES = {"Voiture normale", "Voiture thermique", "Voiture électrique", "Camion"};
    private static final String[] CODES_TYPES = {"NORMALE", "THERMIQUE", "ELECTRIQUE", "CAMION"};

    private final Consumer<Screen> navigate;
    private final Champ.Texte destination = Champ.texte("Gare de Valenciennes", UITheme.CHAMP);
    private final Champ.Texte date = Champ.texte("jj/mm/aaaa", UITheme.CHAMP);
    private final Champ.Texte heure = Champ.texte("hh:mm", UITheme.CHAMP);
    private final JComboBox<String> duree = Champ.liste(UITheme.CHAMP, "1 h", "2 h", "3 h", "4 h", "6 h", "8 h", "12 h", "24 h");
    private final JComboBox<String> type = Champ.liste(UITheme.CHAMP, TYPES);

    public OnboardingView(Consumer<Screen> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout());

        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(UITheme.FOND);
        page.add(heros(), BorderLayout.NORTH);
        page.add(new Page.Bande(cartes(), UITheme.FOND, 38, 48), BorderLayout.CENTER);
        add(Page.pleineLargeur(page, UITheme.FOND), BorderLayout.CENTER);
    }

    // ---------- Bandeau photo + recherche ----------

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

        PanneauPhoto photo = new PanneauPhoto("as-designed/home-hero.jpg", 70, false);
        photo.add(new Page.Bande(contenu, null, 64, 52), BorderLayout.CENTER);
        return photo;
    }

    private JComponent formulaire() {
        date.setText(LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        date.icone(Icones.calendrier(18, UITheme.TEXTE));
        heure.setText("14:00");
        heure.icone(Icones.horloge(18, UITheme.TEXTE));
        destination.gras();
        duree.setSelectedIndex(2);
        type.setSelectedIndex(java.util.Arrays.asList(CODES_TYPES).indexOf("ELECTRIQUE"));

        // colonnes proportionnelles aux largeurs de la maquette
        Ligne champs = new Ligne(8);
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

    // ---------- Cartes du bas ----------

    private JComponent cartes() {
        return UITheme.grille(3, 16,
                carte(Icones.loupe(20, UITheme.LIME), "Chercher",
                        "Zone, date, heure et véhicule : seules les places libres et compatibles s'affichent.", false),
                carte(Icones.carteBancaire(20, UITheme.LIME), "Réserver et payer",
                        "Prix = tarif horaire × durée. La place est bloquée pour toi pendant le paiement.", false),
                carte(Icones.plusCercle(20, UITheme.NOIR), "Tu as une place vide ?",
                        "Ajoute ton parking ou ta place, fixe ton tarif et tes créneaux.", true));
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
}
