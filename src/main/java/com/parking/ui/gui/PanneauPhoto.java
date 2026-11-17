package com.parking.ui.gui;

import javax.swing.*;
import java.awt.*;

/** Panneau dont le fond est une photo recadrée, assombrie par un voile noir. */
public class PanneauPhoto extends JPanel {
    private Image photo;
    private final int voile;      // opacité du voile noir (0 à 255)
    private final boolean degrade; // voile plus sombre en bas (texte posé sur la photo)

    public PanneauPhoto(String chemin, int voile, boolean degrade) {
        super(new BorderLayout());
        this.photo = UITheme.image(chemin);
        this.voile = voile;
        this.degrade = degrade;
        setOpaque(true);
        setBackground(UITheme.NOIR);
    }

    public void setPhoto(String chemin) {
        this.photo = UITheme.image(chemin);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = UITheme.lisse(g0);
        UITheme.dessinerCouvrant(g, photo, getWidth(), getHeight());
        g.setColor(new Color(0, 0, 0, voile));
        g.fillRect(0, 0, getWidth(), getHeight());
        if (degrade) {
            g.setPaint(new GradientPaint(0, getHeight() * 0.45f, new Color(0, 0, 0, 0), 0, getHeight(), new Color(0, 0, 0, 200)));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
        g.dispose();
    }
}
