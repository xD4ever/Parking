package com.parking;

import com.parking.api.Application;
import com.parking.config.Configuration;
import com.parking.dao.ConnexionBD;
import com.parking.ui.MenuConsole;

/**
 * Point d'entrée.
 *  - sans argument : démarre l'API REST (http://localhost:7070/api/v1)
 *  - --console     : lance l'ancien menu texte
 * Responsable : équipe
 */
public class Main {
    public static void main(String[] args) {
        Configuration config = Configuration.charger();
        if (args.length > 0 && args[0].equals("--console")) {
            ConnexionBD.initialiser(config);
            new MenuConsole().demarrer();
        } else {
            Application.demarrer(config);
        }
    }
}
