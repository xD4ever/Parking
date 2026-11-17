package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import javax.swing.*;
import java.awt.*;

public class VehiculesView extends JPanel {
    public VehiculesView(java.util.function.Consumer<Router.Screen> navigate) {
        setLayout(new BorderLayout(0, 24));
        setBackground(UITheme.CREAM);
        setBorder(BorderFactory.createEmptyBorder(35, 48, 35, 48));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.add(UITheme.title("Mes véhicules"), BorderLayout.WEST);
        JButton add = UITheme.button("+ Ajouter un véhicule", true);
        add.addActionListener(e -> JOptionPane.showMessageDialog(this, "Ajoutez votre véhicule depuis votre espace personnel.", "Gareo", JOptionPane.INFORMATION_MESSAGE));
        heading.add(add, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);
        JPanel card = UITheme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel empty = new JLabel("Vous n'avez pas encore ajouté de véhicule.");
        empty.setForeground(UITheme.MUTED);
        card.add(empty);
        add(card, BorderLayout.CENTER);
    }
}
