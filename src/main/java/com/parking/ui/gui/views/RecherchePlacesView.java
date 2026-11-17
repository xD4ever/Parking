package com.parking.ui.gui.views;

import com.parking.ui.gui.Router;
import com.parking.ui.gui.UITheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;

public class RecherchePlacesView extends JPanel {
    public RecherchePlacesView(java.util.function.Consumer<Router.Screen> navigate) {
        setLayout(new BorderLayout(0, 0));
        setBackground(UITheme.CREAM);

        JPanel filters = new JPanel(new BorderLayout(12, 0));
        filters.setBackground(Color.WHITE);
        filters.setBorder(new EmptyBorder(10, 34, 10, 34));
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        chips.setOpaque(false);
        chips.add(chip("⌖  Gare de Valenciennes", false));
        chips.add(chip("Jeu. 5 nov. · 14:00 → 17:00", false));
        chips.add(chip("⚡  Renault Zoé", true));
        chips.add(chip("Type : compatibles", false));
        filters.add(chips, BorderLayout.CENTER);
        JButton modify = UITheme.button("Modifier la recherche", true);
        filters.add(modify, BorderLayout.EAST);
        add(filters, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(26, 0));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(28, 34, 24, 34));
        body.add(resultList(navigate), BorderLayout.WEST);
        body.add(new MapPanel(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
    }

    private JPanel resultList(java.util.function.Consumer<Router.Screen> navigate) {
        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setPreferredSize(new Dimension(535, 0));

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JLabel count = new JLabel("14 places libres");
        count.setFont(new Font("Century Gothic", Font.BOLD, 28));
        JLabel sort = new JLabel("Triées par distance");
        sort.setForeground(UITheme.MUTED);
        heading.add(count, BorderLayout.WEST);
        heading.add(sort, BorderLayout.EAST);
        list.add(heading);
        list.add(Box.createVerticalStrut(18));
        list.add(place("⚡", "Parking Gare · B14", "Électrique · recharge dispo · 350 m", "7,50 €", "2,50 €/h", true, navigate));
        list.add(Box.createVerticalStrut(12));
        list.add(place("▣", "Garage rue Lomprez ·\nPlace 3", "Standard · particulier · 500 m", "5,40 €", "1,80 €/h", false, navigate));
        list.add(Box.createVerticalStrut(12));
        list.add(place("▣", "Parking Centre · C02", "Standard · public · 700 m", "6,00 €", "2,00 €/h", false, navigate));
        list.add(Box.createVerticalStrut(12));
        list.add(place("⚡", "Hôtel de ville · niveau -1", "Électrique · public · 900 m", "7,20 €", "2,40 €/h", false, navigate));
        return list;
    }

    private JPanel place(String icon, String name, String details, String price, String hourly,
                         boolean selected, java.util.function.Consumer<Router.Screen> navigate) {
        JPanel card = new JPanel(new BorderLayout(18, 0));
        card.setBackground(selected ? UITheme.BLACK : Color.WHITE);
        card.setBorder(new LineBorder(selected ? UITheme.TEAL : Color.WHITE, selected ? 2 : 1, true));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 135));
        card.setBorder(new javax.swing.border.CompoundBorder(
                new LineBorder(selected ? UITheme.TEAL : Color.WHITE, selected ? 2 : 1, true),
                new EmptyBorder(18, 18, 18, 18)));

        JLabel marker = new JLabel(icon, SwingConstants.CENTER);
        marker.setOpaque(true);
        marker.setBackground(selected ? UITheme.TEAL : UITheme.FIELD);
        marker.setForeground(UITheme.BLACK);
        marker.setFont(new Font("SansSerif", Font.BOLD, 26));
        marker.setPreferredSize(new Dimension(88, 88));
        card.add(marker, BorderLayout.WEST);

        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("<html>" + name.replace("\n", "<br>") + "</html>");
        title.setFont(new Font("Century Gothic", Font.BOLD, 18));
        title.setForeground(selected ? Color.WHITE : UITheme.INK);
        copy.add(title);
        JLabel detail = new JLabel(details);
        detail.setForeground(selected ? new Color(215, 215, 210) : UITheme.MUTED);
        copy.add(detail);
        card.add(copy, BorderLayout.CENTER);

        JPanel pricePanel = new JPanel();
        pricePanel.setOpaque(false);
        pricePanel.setLayout(new BoxLayout(pricePanel, BoxLayout.Y_AXIS));
        JLabel total = new JLabel(price);
        total.setFont(new Font("Century Gothic", Font.BOLD, 20));
        total.setForeground(selected ? Color.WHITE : UITheme.INK);
        total.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel rate = new JLabel(hourly);
        rate.setForeground(selected ? new Color(215, 215, 210) : UITheme.MUTED);
        rate.setAlignmentX(Component.RIGHT_ALIGNMENT);
        pricePanel.add(total);
        pricePanel.add(rate);
        card.add(pricePanel, BorderLayout.EAST);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                navigate.accept(Router.Screen.DETAIL);
            }
        });
        return card;
    }

    private JButton chip(String text, boolean selected) {
        JButton button = UITheme.button(text, selected);
        button.setForeground(selected ? UITheme.BLACK : UITheme.INK);
        button.setBackground(selected ? UITheme.TEAL : UITheme.FIELD);
        button.setBorder(new LineBorder(selected ? UITheme.TEAL : UITheme.FIELD, 1, true));
        return button;
    }

    private static final class MapPanel extends JPanel {
        MapPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(720, 0));
            setBorder(new EmptyBorder(0, 0, 0, 0));
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(UITheme.BLACK);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 30, 30);
            g.setColor(new Color(38, 38, 36));
            g.setStroke(new BasicStroke(12));
            for (int x = -getHeight(); x < getWidth() + getHeight(); x += 260) {
                g.drawLine(x, 0, x + 170, getHeight());
            }
            for (int y = 110; y < getHeight(); y += 240) {
                g.drawLine(0, y, getWidth(), y + 40);
            }
            marker(g, getWidth() * 0.62, getHeight() * 0.34, "2,50 €", true);
            marker(g, getWidth() * 0.25, getHeight() * 0.26, "1,80 €", false);
            marker(g, getWidth() * 0.78, getHeight() * 0.70, "2,00 €", false);
            marker(g, getWidth() * 0.34, getHeight() * 0.85, "2,40 €", false);
            g.setColor(UITheme.TEAL);
            g.fillOval((int) (getWidth() * .42), (int) (getHeight() * .73), 24, 24);
            g.dispose();
        }

        private void marker(Graphics2D g, double x, double y, String text, boolean selected) {
            int width = 90;
            g.setColor(selected ? UITheme.TEAL : Color.WHITE);
            g.fillRoundRect((int) x - width / 2, (int) y - 22, width, 44, 16, 16);
            g.setColor(UITheme.BLACK);
            g.setFont(new Font("Century Gothic", Font.BOLD, 16));
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(text, (int) x - metrics.stringWidth(text) / 2, (int) y + 6);
        }
    }
}
