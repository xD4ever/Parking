package com.parking.config;

import java.io.IOException;
import java.io.InputStream;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Configuration de l'application.
 * Ordre de priorité : variable d'environnement (DB_URL) > propriété système (-Ddb.url) > config.properties.
 * Nom de la variable : points -> « _ », majuscules, et « _ » entre les mots d'une clé en camelCase
 * (admin.motDePasse -> ADMIN_MOT_DE_PASSE).
 */
public class Configuration {
    private final Properties proprietes;
    private final Map<String, String> environnement;

    public Configuration(Properties proprietes, Map<String, String> environnement) {
        this.proprietes = proprietes;
        this.environnement = environnement;
    }

    /** Charge config.properties depuis le classpath + variables d'environnement. */
    public static Configuration charger() {
        Properties p = new Properties();
        try (InputStream in = Configuration.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (in != null) {
                p.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de lire config.properties", e);
        }
        return new Configuration(p, System.getenv());
    }

    /** Copie de cette configuration avec des valeurs forcées (utilisé par les tests). */
    public Configuration avec(Map<String, String> surcharges) {
        Properties p = new Properties();
        p.putAll(proprietes);
        p.putAll(surcharges);
        Map<String, String> env = new java.util.HashMap<>(environnement);
        surcharges.keySet().forEach(k -> {
            env.remove(nomVariable(k));
            env.remove(ancienNomVariable(k));
        });
        return new Configuration(p, env);
    }

    public String get(String cle, String defaut) {
        String env = environnement.get(nomVariable(cle));
        if (env == null || env.isBlank()) {
            env = environnement.get(ancienNomVariable(cle));
        }
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        String sys = System.getProperty(cle);
        if (sys != null && !sys.isBlank()) {
            return sys.trim();
        }
        String val = proprietes.getProperty(cle);
        return (val == null || val.isBlank()) ? defaut : val.trim();
    }

    public String get(String cle) {
        return get(cle, null);
    }

    public int getInt(String cle, int defaut) {
        String v = get(cle);
        return v == null ? defaut : Integer.parseInt(v);
    }

    public boolean getBoolean(String cle, boolean defaut) {
        String v = get(cle);
        return v == null ? defaut : Boolean.parseBoolean(v);
    }

    public List<String> getListe(String cle) {
        List<String> res = new ArrayList<>();
        String v = get(cle);
        if (v != null) {
            for (String s : v.split(",")) {
                if (!s.isBlank()) {
                    res.add(s.trim());
                }
            }
        }
        return res;
    }

    public ZoneId fuseau() {
        return ZoneId.of(get("app.fuseau", "Europe/Paris"));
    }

    /** Nom de la variable d'environnement d'une clé : admin.motDePasse -> ADMIN_MOT_DE_PASSE, db.url -> DB_URL. */
    static String nomVariable(String cle) {
        return cle.replaceAll("([a-z0-9])([A-Z])", "$1_$2").replace('.', '_').toUpperCase();
    }

    /** Ancienne forme, encore acceptée : admin.motDePasse -> ADMIN_MOTDEPASSE. */
    static String ancienNomVariable(String cle) {
        return cle.replace('.', '_').toUpperCase();
    }
}
