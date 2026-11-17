package com.parking.ui.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Groupe de boutons dont un seul est sélectionné (onglets, choix du type de véhicule...).
 * Le bouton choisi prend le style « actif », les autres le style « inactif ».
 */
public class Selecteur {
    private final Bouton.Style actif;
    private final Bouton.Style inactif;
    private final List<Bouton> boutons = new ArrayList<>();
    private IntConsumer auChangement = i -> { };
    private int choix = 0;

    public Selecteur(Bouton.Style actif, Bouton.Style inactif) {
        this.actif = actif;
        this.inactif = inactif;
    }

    public Bouton ajouter(String texte) {
        Bouton b = new Bouton(texte, boutons.isEmpty() ? actif : inactif);
        int index = boutons.size();
        b.addActionListener(e -> choisir(index));
        boutons.add(b);
        return b;
    }

    public Selecteur auChangement(IntConsumer action) {
        this.auChangement = action;
        return this;
    }

    public void choisir(int index) {
        choix = index;
        for (int i = 0; i < boutons.size(); i++) {
            boutons.get(i).setStyle(i == index ? actif : inactif);
        }
        auChangement.accept(index);
    }

    public int getChoix() {
        return choix;
    }

    public List<Bouton> getBoutons() {
        return boutons;
    }
}
