package com.parking.ui.gui.views;

import com.parking.ui.gui.Router;
import com.parking.ui.gui.UITheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ReservationsView extends JPanel {
    public ReservationsView(java.util.function.Consumer<Router.Screen> navigate) {
        setLayout(new BorderLayout(0, 22));
        setBackground(UITheme.CREAM);
        setBorder(new EmptyBorder(34, 56, 34, 56));
        add(UITheme.title("Mes réservations"), BorderLayout.NORTH);
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        JPanel current = new UITheme.RoundedPanel(UITheme.BLACK);
        current.setLayout(new BorderLayout(20, 0));
        current.setBorder(new EmptyBorder(24, 28, 24, 28));
        JLabel info = new JLabel("<html><font color='#DBFF27'>CONFIRMÉE · EN COURS</font><br><font color='white' size='5'><b>Parking Gare · B14</b></font><br><font color='#CCCCCC'>Renault Zoé · aujourd'hui 14:00 → 17:00 · 7,50 €</font></html>");
        current.add(info, BorderLayout.WEST);
        JLabel timer = new JLabel("<html><font color='white' size='6'>2:46</font> <font color='#BBBBBB'>restantes</font><br><font color='#DDFF27'>━━━━</font></html>");
        current.add(timer, BorderLayout.CENTER);
        JButton live = UITheme.button("Suivi en direct", true);
        live.addActionListener(e -> navigate.accept(Router.Screen.LIVE));
        current.add(live, BorderLayout.EAST);
        current.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(current);
        body.add(Box.createVerticalStrut(22));
        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        tabs.setOpaque(false);
        tabs.add(UITheme.button("Toutes", true));
        tabs.add(UITheme.button("À venir", false));
        tabs.add(UITheme.button("Terminées", false));
        tabs.add(UITheme.button("Annulées", false));
        tabs.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(tabs);
        body.add(Box.createVerticalStrut(18));
        JPanel table = UITheme.card();
        table.setLayout(new GridLayout(5, 5, 0, 0));
        String[] cells = {"Place", "Créneau", "Véhicule", "Montant", "Statut",
                "Garage rue Lomprez · Place 3", "Ven. 6 nov. · 08:00 → 12:00", "Peugeot 208", "7,20 €", "EN ATTENTE",
                "Stade Nord · P2", "Sam. 7 nov. · 18:30 → 23:30", "Renault Zoé", "12,50 €", "CONFIRMÉE",
                "Parking Centre · C02", "Lun. 2 nov. · 10:00 → 12:00", "Peugeot 208", "4,00 €", "TERMINÉE",
                "Allée privée Saint-Saulve", "Sam. 31 oct. · 14:00 → 16:00", "Renault Zoé", "0,00 €", "ANNULÉE"};
        for (int i = 0; i < cells.length; i++) {
            JLabel label = new JLabel("  " + cells[i]);
            label.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.LINE));
            if (i < 5 || i % 5 == 0) label.setFont(new Font("SansSerif", Font.BOLD, 14));
            table.add(label);
        }
        table.setAlignmentX(Component.LEFT_ALIGNMENT);
        table.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));
        body.add(table);
        add(body, BorderLayout.CENTER);
    }
}
