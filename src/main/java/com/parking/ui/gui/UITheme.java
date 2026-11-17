package com.parking.ui.gui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.net.URL;

public final class UITheme {
    public static final Color INK = new Color(12, 12, 12);
    public static final Color MUTED = new Color(101, 101, 98);
    public static final Color TEAL = new Color(143, 165, 23);
    public static final Color TEAL_TEXT = new Color(78, 92, 0);
    public static final Color TEAL_DARK = new Color(12, 12, 12);
    public static final Color MINT = new Color(242, 255, 164);
    public static final Color CREAM = new Color(235, 235, 231);
    public static final Color FIELD = new Color(229, 229, 225);
    public static final Color LINE = new Color(209, 209, 205);
    public static final Color BLACK = new Color(12, 12, 12);
    public static final Font BODY = new Font("Century Gothic", Font.PLAIN, 14);
    public static final Font BODY_BOLD = new Font("Century Gothic", Font.BOLD, 14);
    public static final Font TITLE = new Font("Century Gothic", Font.PLAIN, 46);

    private UITheme() { }

    public static void apply() {
        UIManager.put("Panel.background", CREAM);
        UIManager.put("Label.font", BODY);
        UIManager.put("Button.font", BODY_BOLD);
        UIManager.put("TextField.font", BODY);
        UIManager.put("PasswordField.font", BODY);
        UIManager.put("ComboBox.font", BODY);
        UIManager.put("TextField.caretForeground", TEAL_DARK);
        UIManager.put("TextField.selectionBackground", MINT);
    }

    public static JPanel page() {
        JPanel panel = new JPanel(new BorderLayout(0, 24));
        panel.setBackground(CREAM);
        panel.setBorder(new EmptyBorder(28, 48, 36, 48));
        return panel;
    }

    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(TITLE);
        label.setForeground(INK);
        return label;
    }

    public static JLabel eyebrow(String text) {
        JLabel label = new JLabel(text.toUpperCase());
        label.setFont(new Font("SansSerif", Font.BOLD, 11));
        label.setForeground(TEAL_TEXT);
        return label;
    }

    public static JButton button(String text, boolean primary) {
        JButton button = new RoundedButton(text, primary);
        button.setForeground(primary ? TEAL : INK);
        button.setBackground(primary ? BLACK : Color.WHITE);
        button.setBorder(new EmptyBorder(12, 22, 12, 22));
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JPanel card() {
        JPanel panel = new RoundedPanel(Color.WHITE);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        return panel;
    }

    public static JTextField field(String placeholder) {
        JTextField field = new JTextField();
        field.setToolTipText(placeholder);
        field.setBackground(FIELD);
        field.setBorder(new CompoundBorder(new LineBorder(FIELD, 1, true),
                new EmptyBorder(12, 14, 12, 14)));
        field.setPreferredSize(new Dimension(220, 42));
        return field;
    }

    public static ImageIcon asset(String relativePath, int width, int height) {
        String path = "gareo-assets/" + relativePath;
        URL resource = UITheme.class.getClassLoader().getResource(path);
        Image image = null;
        if (resource != null) {
            image = new ImageIcon(resource).getImage();
        } else {
            File file = new File("src/gareo-assets/" + relativePath);
            if (file.isFile()) image = new ImageIcon(file.getAbsolutePath()).getImage();
        }
        if (image == null) return new ImageIcon();
        return new ImageIcon(image.getScaledInstance(width, height, Image.SCALE_SMOOTH));
    }

    public static class RoundedPanel extends JPanel {
        private final Color color;
        public RoundedPanel(Color color) { this.color = color; setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 28, 28));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class RoundedButton extends JButton {
            private final boolean primary;

            private RoundedButton(String text, boolean primary) {
                super(text);
                this.primary = primary;
                setContentAreaFilled(false);
                setBorderPainted(false);
            }

            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(getModel().isPressed() ? (primary ? new Color(180, 210, 25) : FIELD) : getBackground());
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                if (!primary) {
                    g.setColor(INK);
                    g.setStroke(new BasicStroke(2));
                    g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, getHeight(), getHeight());
                }
                g.dispose();
                super.paintComponent(graphics);
        }
    }
}
