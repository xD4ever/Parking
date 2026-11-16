package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import javax.swing.*;
import java.awt.*;

public class ModeInviteView extends JPanel {
    public ModeInviteView(java.util.function.Consumer<Router.Screen> navigate) {
        setLayout(new GridBagLayout());
        setBackground(UITheme.CREAM);
        JPanel card = UITheme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel title = UITheme.title("Mode invité");
        title.setFont(new Font("SansSerif", Font.BOLD, 30));
        card.add(title);
        card.add(Box.createVerticalStrut(10));
        JLabel text = new JLabel("<html>Vous pouvez rechercher une place sans compte.<br>Créez-en un pour enregistrer vos réservations.</html>");
        text.setForeground(UITheme.MUTED);
        card.add(text);
        card.add(Box.createVerticalStrut(22));
        JButton search = UITheme.button("Rechercher une place", true);
        search.addActionListener(e -> navigate.accept(Router.Screen.SEARCH));
        card.add(search);
        card.add(Box.createVerticalStrut(10));
        JButton account = UITheme.button("Créer un compte", false);
        account.addActionListener(e -> navigate.accept(Router.Screen.AUTH));
        card.add(account);
        add(card);
    }
}
