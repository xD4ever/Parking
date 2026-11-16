package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class LiveTrackingView extends JPanel {
    public LiveTrackingView(java.util.function.Consumer<Router.Screen> navigate) {
        setLayout(new BorderLayout(24, 20));
        setBackground(UITheme.CREAM);
        setBorder(new EmptyBorder(35, 55, 35, 55));
        add(new JLabel("<html><font size='6'>Suivi <b>en direct</b> · Parking Gare B14</font></html>"), BorderLayout.NORTH);
        JPanel alert = new JPanel(new BorderLayout());
        alert.setBackground(UITheme.BLACK);
        alert.setBorder(new EmptyBorder(30, 35, 30, 35));
        alert.add(new JLabel("<html><font color='#FF8F80'>DÉPASSEMENT EN COURS</font><br><font color='white' size='7'>10:32</font><br><font color='#CCCCCC'>Créneau terminé à 17:00 · tarif majoré</font></html>"), BorderLayout.CENTER);
        alert.add(new JLabel("<html><font color='#FF8F80' size='6'>+ 0,66 €</font></html>"), BorderLayout.EAST);
        add(alert, BorderLayout.CENTER);
        JButton release = UITheme.button("J'ai libéré la place", false);
        release.addActionListener(e -> navigate.accept(Router.Screen.RESERVATIONS));
        add(release, BorderLayout.SOUTH);
    }
}
