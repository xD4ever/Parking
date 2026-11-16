package com.parking.ui.gui.views;

import com.parking.ui.gui.Router;
import com.parking.ui.gui.UITheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class OnboardingView extends JPanel {
    public OnboardingView(java.util.function.Consumer<Router.Screen> navigate) {
        setLayout(new BorderLayout());
        setBackground(UITheme.CREAM);

        Hero hero = new Hero(navigate);
        add(hero, BorderLayout.CENTER);

        JPanel cards = new JPanel(new GridLayout(1, 3, 16, 0));
        cards.setBackground(UITheme.CREAM);
        cards.setBorder(new EmptyBorder(28, 48, 34, 48));
        cards.setPreferredSize(new Dimension(0, 230));
        cards.setMinimumSize(new Dimension(0, 190));
        cards.add(infoCard("⌕", "Chercher",
                "Zone, date, heure et véhicule : seules les places libres et compatibles s'affichent.", false));
        cards.add(infoCard("▣", "Réserver et payer",
                "Prix = tarif horaire × durée. La place est bloquée pour toi pendant le paiement.", false));
        cards.add(infoCard("⊕", "Tu as une place vide ?",
                "Ajoute ton parking ou ta place, fixe ton tarif et tes créneaux.", true));
        add(cards, BorderLayout.SOUTH);
    }

    private JPanel infoCard(String icon, String title, String text, boolean dark) {
        JPanel card = new UITheme.RoundedPanel(dark ? UITheme.BLACK : Color.WHITE);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(24, 24, 22, 24));
        JLabel iconLabel = new JLabel(icon);
        iconLabel.setOpaque(true);
        iconLabel.setBackground(dark ? UITheme.TEAL : UITheme.BLACK);
        iconLabel.setForeground(dark ? UITheme.BLACK : UITheme.TEAL);
        iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
        iconLabel.setFont(new Font("SansSerif", Font.BOLD, 22));
        iconLabel.setPreferredSize(new Dimension(44, 44));
        iconLabel.setMaximumSize(new Dimension(44, 44));
        card.add(iconLabel);
        card.add(Box.createVerticalStrut(18));
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("SansSerif", Font.BOLD, 20));
        heading.setForeground(dark ? Color.WHITE : UITheme.BLACK);
        card.add(heading);
        card.add(Box.createVerticalStrut(8));
        JLabel copy = new JLabel("<html>" + text + "</html>");
        copy.setForeground(dark ? new Color(220, 220, 215) : UITheme.MUTED);
        copy.setFont(new Font("SansSerif", Font.PLAIN, 14));
        card.add(copy);
        if (dark) {
            card.add(Box.createVerticalStrut(17));
            JButton action = UITheme.button("Ajouter un parking", false);
            action.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.add(action);
        }
        return card;
    }

    private static final class Hero extends JPanel {
        private final ImageIcon image = UITheme.asset("photos/garage-cars.jpg", 1600, 850);

        Hero(java.util.function.Consumer<Router.Screen> navigate) {
            setOpaque(false);
            setLayout(new BorderLayout());
            JPanel content = new JPanel(new BorderLayout(0, 0));
            content.setOpaque(false);
            content.setBorder(new EmptyBorder(42, 72, 22, 72));
            content.setMinimumSize(new Dimension(680, 0));

            JPanel introduction = new JPanel();
            introduction.setOpaque(false);
            introduction.setLayout(new BoxLayout(introduction, BoxLayout.Y_AXIS));
            JLabel eyebrow = UITheme.eyebrow("Parking entre particuliers et parkings publics");
            eyebrow.setForeground(UITheme.TEAL);
            introduction.add(eyebrow);
            introduction.add(Box.createVerticalStrut(16));
            JLabel title = new JLabel("<html><font color='#FFFFFF'>Ta place,<br><b>sans tourner en rond.</b></font></html>");
            title.setFont(new Font("Century Gothic", Font.PLAIN, 42));
            introduction.add(title);
            introduction.add(Box.createVerticalStrut(10));
            JLabel intro = new JLabel("<html><font color='#FFFFFF'>Réserve une place libre près de ta destination, maintenant ou<br>pour demain. Seules les places compatibles avec ton véhicule s'affichent.</font></html>");
            intro.setFont(new Font("Century Gothic", Font.PLAIN, 14));
            introduction.add(intro);
            content.add(introduction, BorderLayout.NORTH);

            JPanel search = new UITheme.RoundedPanel(Color.WHITE);
            search.setLayout(new BorderLayout(0, 10));
            search.setBorder(new EmptyBorder(16, 16, 16, 16));
            search.setPreferredSize(new Dimension(900, 148));
            search.setMinimumSize(new Dimension(600, 148));
            search.setMaximumSize(new Dimension(Integer.MAX_VALUE, 148));
            JPanel fields = new JPanel(new GridLayout(1, 5, 8, 0));
            fields.setOpaque(false);
            fields.setPreferredSize(new Dimension(0, 62));
            fields.setMinimumSize(new Dimension(0, 62));
            fields.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
            fields.add(field("Destination", "Gare de Valenciennes"));
            fields.add(field("Date", "05/11/2026"));
            fields.add(field("Heure", "14:00"));
            fields.add(field("Durée", "3 h"));
            fields.add(field("Type de véhicule", "Voiture électrique"));
            search.add(fields, BorderLayout.CENTER);
            JButton find = UITheme.button("⌕  Rechercher", true);
            find.addActionListener(e -> navigate.accept(Router.Screen.SEARCH));
            search.add(find, BorderLayout.SOUTH);
            JPanel searchBlock = new JPanel(new BorderLayout(0, 12));
            searchBlock.setOpaque(false);
            searchBlock.add(search, BorderLayout.NORTH);
            JLabel note = new JLabel("Sans compte, choisis simplement le type de véhicule. Le compte n'est demandé qu'au moment de réserver.");
            note.setFont(new Font("Century Gothic", Font.PLAIN, 12));
            note.setForeground(Color.WHITE);
            searchBlock.add(note, BorderLayout.SOUTH);
            content.add(searchBlock, BorderLayout.SOUTH);
            add(content, BorderLayout.CENTER);
        }

        private JPanel field(String label, String value) {
            JPanel field = new JPanel(new BorderLayout(0, 4));
            field.setOpaque(false);
            JLabel caption = new JLabel(label);
            caption.setFont(new Font("SansSerif", Font.BOLD, 11));
            caption.setForeground(UITheme.MUTED);
            field.add(caption, BorderLayout.NORTH);
            JLabel input = new JLabel(value);
            input.setOpaque(true);
            input.setBackground(UITheme.FIELD);
            input.setBorder(new EmptyBorder(13, 12, 13, 12));
            field.add(input, BorderLayout.CENTER);
            return field;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            int width = getWidth();
            int height = getHeight();
            double scale = Math.max((double) width / image.getIconWidth(), (double) height / image.getIconHeight());
            int imageWidth = (int) (image.getIconWidth() * scale);
            int imageHeight = (int) (image.getIconHeight() * scale);
            g.drawImage(image.getImage(), (width - imageWidth) / 2, (height - imageHeight) / 2, imageWidth, imageHeight, null);
            g.setColor(new Color(0, 0, 0, 158));
            g.fillRect(0, 0, width, height);
            g.dispose();
        }
    }
}
