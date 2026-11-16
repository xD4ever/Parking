package com.parking;

import com.parking.ui.gui.GareoMainFrame;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        // Enable anti-aliasing for text and 2D graphics
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            GareoMainFrame app = new GareoMainFrame();
            app.setVisible(true);
        });
    }
}
