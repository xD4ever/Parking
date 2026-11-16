package com.parking.ui.gui.views;

import com.parking.ui.gui.*;
import javax.swing.*;
import java.awt.*;

public class ProSpaceView extends JPanel {
    public ProSpaceView(java.util.function.Consumer<Router.Screen> navigate) {
        setLayout(new BorderLayout());
        setBackground(UITheme.CREAM);
        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        copy.setBorder(BorderFactory.createEmptyBorder(55, 55, 30, 35));
        copy.add(UITheme.eyebrow("Pour les propriétaires"));
        copy.add(Box.createVerticalStrut(16));
        copy.add(UITheme.title("<html>Votre place<br>peut rapporter.</html>"));
        copy.add(Box.createVerticalStrut(18));
        JLabel text = new JLabel("<html>Louez votre garage ou votre place de parking<br>quand vous ne l'utilisez pas.</html>");
        text.setForeground(UITheme.MUTED);
        text.setFont(new Font("SansSerif", Font.PLAIN, 17));
        copy.add(text);
        copy.add(Box.createVerticalStrut(30));
        JButton start = UITheme.button("Proposer ma place  →", true);
        start.addActionListener(e -> JOptionPane.showMessageDialog(this, "La mise en location sera bientôt disponible.", "Espace pro", JOptionPane.INFORMATION_MESSAGE));
        copy.add(start);
        JLabel image = new JLabel(UITheme.asset("as-designed/pro-hero.jpg", 560, 530));
        image.setBorder(BorderFactory.createEmptyBorder(30, 0, 30, 30));
        add(copy, BorderLayout.WEST);
        add(image, BorderLayout.CENTER);
    }
}
