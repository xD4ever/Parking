package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class PlaceDetailView extends JPanel {
    public PlaceDetailView(java.util.function.Consumer<Router.Screen> navigate) {
        setLayout(new BorderLayout(24, 18));
        setBackground(UITheme.CREAM);
        setBorder(new EmptyBorder(30, 55, 30, 55));
        JPanel left = new JPanel(new BorderLayout(0, 18));
        left.setOpaque(false);
        left.add(new JLabel("<html><font size='5'><b>Parking Gare · place B14</b></font><br><font color='#666666'>Place de la Gare, Valenciennes · 350 m de ta destination</font></html>"), BorderLayout.NORTH);
        JLabel parking = new JLabel(UITheme.asset("photos/garage-cars.jpg", 750, 350));
        left.add(parking, BorderLayout.CENTER);
        left.add(new JLabel("<html><b>Type</b> Électrique &nbsp;&nbsp; <b>Tarif</b> 2,50 €/h &nbsp;&nbsp; <b>Accès</b> Lecture de plaque &nbsp;&nbsp; <b>Hauteur max</b> 1,90 m</html>"), BorderLayout.SOUTH);
        add(left, BorderLayout.CENTER);
        JPanel booking = UITheme.card();
        booking.setLayout(new BoxLayout(booking, BoxLayout.Y_AXIS));
        booking.add(UITheme.title("Réserver cette place"));
        booking.add(Box.createVerticalStrut(18));
        booking.add(new JLabel("Arrivée"));
        booking.add(new JLabel("Jeu. 5 nov. · 14:00"));
        booking.add(Box.createVerticalStrut(14));
        booking.add(new JLabel("Durée"));
        booking.add(new JLabel("3 h · fin 17:00"));
        booking.add(Box.createVerticalStrut(20));
        booking.add(new JLabel("Total"));
        JLabel total = new JLabel("7,50 €");
        total.setFont(new Font("SansSerif", Font.BOLD, 30));
        booking.add(total);
        booking.add(Box.createVerticalStrut(20));
        JButton pay = UITheme.button("Réserver et payer 7,50 €", true);
        pay.addActionListener(e -> navigate.accept(Router.Screen.PAYMENT));
        booking.add(pay);
        add(booking, BorderLayout.EAST);
    }
}
