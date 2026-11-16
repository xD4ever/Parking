package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class PaiementView extends JPanel {
    public PaiementView(java.util.function.Consumer<Router.Screen> navigate) {
        setLayout(new GridBagLayout());
        setBackground(UITheme.CREAM);
        JPanel card = UITheme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(30, 36, 30, 36));
        card.add(UITheme.title("Paiement"));
        card.add(Box.createVerticalStrut(20));
        card.add(new JLabel("Carte bancaire"));
        card.add(UITheme.field("4242 4242 4242 4242"));
        card.add(Box.createVerticalStrut(12));
        card.add(new JLabel("Nom sur la carte"));
        card.add(UITheme.field("Malek Zouch"));
        card.add(Box.createVerticalStrut(20));
        JButton confirm = UITheme.button("Payer 7,50 €", true);
        confirm.addActionListener(e -> navigate.accept(Router.Screen.RESERVATIONS));
        card.add(confirm);
        add(card);
    }
}
