package com.parking.ui.gui;

import com.parking.ui.gui.views.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class GareoMainFrame extends JFrame {
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel navigation = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

    public GareoMainFrame() {
        UITheme.apply();
        setTitle("Gareo — Le parking, autrement");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 650));
        setSize(1280, 820);
        setResizable(true);
        setLocationRelativeTo(null);

        content.setBackground(UITheme.CREAM);
        content.add(new OnboardingView(this::show), Router.Screen.HOME.name());
        content.add(new AuthView(this::show), Router.Screen.AUTH.name());
        content.add(new RecherchePlacesView(this::show), Router.Screen.SEARCH.name());
        content.add(new ReservationsView(this::show), Router.Screen.RESERVATIONS.name());
        content.add(new VehiculesView(this::show), Router.Screen.VEHICLES.name());
        content.add(new VehiculesView(this::show), Router.Screen.PROFILE.name());
        content.add(new ProSpaceView(this::show), Router.Screen.PRO.name());
        content.add(new PlaceDetailView(this::show), Router.Screen.DETAIL.name());
        content.add(new PaiementView(this::show), Router.Screen.PAYMENT.name());
        content.add(new LiveTrackingView(this::show), Router.Screen.LIVE.name());
        content.add(new ModeInviteView(this::show), Router.Screen.GUEST.name());

        setLayout(new BorderLayout());
        add(header(), BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);
        show(Router.Screen.HOME);
    }

    private JPanel header() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UITheme.BLACK);
        header.setPreferredSize(new Dimension(0, 72));
        header.setBorder(BorderFactory.createEmptyBorder(12, 34, 12, 34));
        JLabel logo = new JLabel("<html><span style='background:#DDFF27;color:#0C0C0C;padding:8px 10px;border-radius:10px'>P</span>&nbsp; <b>Garéo</b></html>");
        logo.setFont(new Font("Century Gothic", Font.BOLD, 22));
        logo.setForeground(Color.WHITE);
        logo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logo.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) { show(Router.Screen.HOME); }
        });
        navigation.setBackground(UITheme.BLACK);
        addNav("⌂  Accueil", Router.Screen.HOME);
        addNav("▣  Mes réservations", Router.Screen.RESERVATIONS);
        addNav("⊕  Ajouter un parking", Router.Screen.PRO);
        JButton login = UITheme.button("Se connecter", false);
        login.addActionListener(e -> show(Router.Screen.AUTH));
        navigation.add(login);
        JButton account = UITheme.button("Créer un compte", true);
        account.addActionListener(e -> show(Router.Screen.AUTH));
        navigation.add(account);
        header.add(logo, BorderLayout.WEST);
        header.add(navigation, BorderLayout.EAST);
        return header;
    }

    private void addNav(String text, Router.Screen screen) {
        JButton button = new JButton(text);
        button.setBorder(new EmptyBorder(10, 12, 10, 12));
        button.setContentAreaFilled(false);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setFont(UITheme.BODY_BOLD);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> show(screen));
        navigation.add(button);
    }

    public void show(Router.Screen screen) {
        cards.show(content, screen.name());
    }
}
