package com.parking;

import com.parking.api.Application;
import com.parking.config.Configuration;
import com.parking.ui.gui.ApiClient;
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

        String erreurDemarrage = null;
        if (!mode.equals("--gui")) {
            try {
                Application.demarrer(config);
            } catch (RuntimeException e) {
                erreurDemarrage = e.getMessage();
                System.err.println("Impossible de démarrer l'API : " + erreurDemarrage);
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

        String erreur = erreurDemarrage;
        SwingUtilities.invokeLater(() -> {
            GareoMainFrame app = new GareoMainFrame();
            app.setVisible(true);
            verifierApi(app, erreur);
        });
    }

    /**
     * Si l'API ne répond pas, explique pourquoi dès l'ouverture (sinon chaque écran afficherait « serveur injoignable »).
     * Si l'API n'a pas pu démarrer ici mais qu'une autre instance répond déjà sur le même port, tout va bien.
     */
    private static void verifierApi(JFrame fenetre, String erreurDemarrage) {
        ApiClient api = GareoContext.getInstance().getApi();
        try {
            api.get("/sante");
        } catch (ApiClient.ErreurApi e) {
            String message = "L'interface ne peut pas joindre l'API (" + api.getUrlBase() + ").\n\n"
                    + (erreurDemarrage != null ? "Démarrage de l'API impossible :\n" + erreurDemarrage + "\n\n" : "")
                    + "Vérifie les variables d'environnement de la configuration d'exécution (voir le README) :\n"
                    + "DB_URL, DB_USER, DB_PASSWORD pour PostgreSQL, et JWT_SECRET (32 caractères minimum ou absent).";
            JOptionPane.showMessageDialog(fenetre, message, "API indisponible", JOptionPane.ERROR_MESSAGE);
        }
    }
}
