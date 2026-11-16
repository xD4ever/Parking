package com.parking.dao;

import com.parking.config.Configuration;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Point d'accès unique à la base PostgreSQL (pool de connexions HikariCP).
 * Responsable : Youssef
 */
public class ConnexionBD {

    /** Code exécuté avec une connexion ouverte. */
    public interface TravailSQL<T> {
        T executer(Connection conn) throws SQLException;
    }

    private static HikariDataSource pool;

    /** Ouvre le pool à partir de la configuration (appelé une fois au démarrage). */
    public static synchronized void initialiser(Configuration config) {
        fermerPool();
        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(config.get("db.url", "jdbc:postgresql://localhost:5432/parking"));
        hc.setUsername(config.get("db.user", "postgres"));
        hc.setPassword(config.get("db.password", ""));
        hc.setMaximumPoolSize(config.getInt("db.pool.taille", 10));
        hc.setPoolName("parking-pool");
        pool = new HikariDataSource(hc);
    }

    public static Connection getConnection() throws SQLException {
        if (pool == null) {
            initialiser(Configuration.charger());
        }
        return pool.getConnection();
    }

    /** Exécute un travail avec une connexion en auto-commit. */
    public static <T> T avec(TravailSQL<T> travail) {
        try (Connection conn = getConnection()) {
            return travail.executer(conn);
        } catch (SQLException e) {
            throw new DAOException(e);
        }
    }

    /**
     * Exécute un travail dans UNE transaction en isolation SERIALIZABLE.
     * Commit si tout va bien, rollback si une exception est levée.
     */
    public static <T> T enTransaction(TravailSQL<T> travail) {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            try {
                T resultat = travail.executer(conn);
                conn.commit();
                return resultat;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DAOException(e);
        }
    }

    /** Exécute un script SQL du classpath (schema.sql, reset.sql). Les instructions sont séparées par ';'. */
    public static void executerScript(String ressource) {
        String contenu;
        try (InputStream in = ConnexionBD.class.getClassLoader().getResourceAsStream(ressource)) {
            if (in == null) {
                throw new IllegalStateException("Script introuvable : " + ressource);
            }
            contenu = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        StringBuilder sansCommentaires = new StringBuilder();
        for (String ligne : contenu.split("\n")) {
            int idx = ligne.indexOf("--");
            sansCommentaires.append(idx >= 0 ? ligne.substring(0, idx) : ligne).append('\n');
        }
        avec(conn -> {
            try (Statement st = conn.createStatement()) {
                for (String instruction : sansCommentaires.toString().split(";")) {
                    if (!instruction.isBlank()) {
                        st.execute(instruction);
                    }
                }
            }
            return null;
        });
    }

    public static synchronized void fermerPool() {
        if (pool != null) {
            pool.close();
            pool = null;
        }
    }
}
