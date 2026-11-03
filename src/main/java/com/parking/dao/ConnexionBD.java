package com.parking.dao;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

// Responsable : Youssef
public class ConnexionBD {
    private static final Properties properties = new Properties();

    static {
        try (InputStream input = ConnexionBD.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (input != null) {
                properties.load(input);
                String driver = properties.getProperty("db.driver");
                if (driver != null && !driver.isEmpty()) {
                    Class.forName(driver);
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Erreur de chargement de la configuration de base de données : " + e.getMessage());
        }
    }

    public static Connection getConnection() throws SQLException {
        String url = properties.getProperty("db.url", "jdbc:mysql://localhost:3306/parking_db");
        String user = properties.getProperty("db.user", "root");
        String password = properties.getProperty("db.password", "root");
        return DriverManager.getConnection(url, user, password);
    }

    public static void fermer(AutoCloseable... closeables) {
        for (AutoCloseable c : closeables) {
            if (c != null) {
                try {
                    c.close();
                } catch (Exception e) {
                    System.err.println("Erreur lors de la fermeture de la ressource JDBC : " + e.getMessage());
                }
            }
        }
    }
}
