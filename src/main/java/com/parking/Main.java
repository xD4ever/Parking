package com.parking;

import com.parking.api.Application;
import com.parking.config.Configuration;
import com.parking.ui.gui.GareoContext;
import com.parking.ui.gui.GareoMainFrame;

import javax.swing.*;

/**
 * Point d'entrée.
 *  - sans argument : démarre l'API REST puis ouvre l'interface graphique Gareo, qui parle à l'API en HTTP
 *  - --api         : démarre seulement l'API REST (http://localhost:7070/api/v1)
 *  - --gui         : ouvre seulement l'interface (l'API doit déjà tourner, sur API_URL si défini)
 * Responsable : équipe
 */
public class Main {
    public static void main(String[] args) {
        String mode = args.length > 0 ? args[0] : "";
        Configuration config = Configuration.charger();

        if (!mode.equals("--gui")) {
            try {
                Application.demarrer(config);
            } catch (RuntimeException e) {
                System.err.println("Impossible de démarrer l'API (base PostgreSQL joignable ? DB_PASSWORD défini ?) : " + e.getMessage());
                if (mode.equals("--api")) {
                    System.exit(1);
                }
            }
        }
        if (mode.equals("--api")) {
            return;
        }

        // L'interface appelle l'API REST (même machine par défaut)
        String urlApi = config.get("api.url", "http://localhost:" + config.getInt("app.port", 7070) + Application.PREFIXE);
        GareoContext.getInstance().configurer(urlApi);

        // Lissage du texte et des graphismes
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
