package com.parking.config;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class ConfigurationTest {

    @Test
    void nomDesVariablesDEnvironnement() {
        assertEquals("DB_URL", Configuration.nomVariable("db.url"));
        assertEquals("DB_POOL_TAILLE", Configuration.nomVariable("db.pool.taille"));
        assertEquals("ADMIN_MOT_DE_PASSE", Configuration.nomVariable("admin.motDePasse"));
        assertEquals("JWT_DUREE_HEURES", Configuration.nomVariable("jwt.dureeHeures"));
    }

    @Test
    void variableDEnvironnementPrioritaireEtAncienNomAccepte() {
        Properties p = new Properties();
        p.setProperty("admin.motDePasse", "fichier");
        assertEquals("env", new Configuration(p, Map.of("ADMIN_MOT_DE_PASSE", "env")).get("admin.motDePasse"));
        assertEquals("ancien", new Configuration(p, Map.of("ADMIN_MOTDEPASSE", "ancien")).get("admin.motDePasse"));
        assertEquals("fichier", new Configuration(p, Map.of()).get("admin.motDePasse"));
    }

    @Test
    void surchargeDesTestsIgnoreLEnvironnement() {
        Configuration c = new Configuration(new Properties(), Map.of("ADMIN_MOT_DE_PASSE", "env", "ADMIN_MOTDEPASSE", "ancien"))
                .avec(Map.of("admin.motDePasse", "test"));
        assertEquals("test", c.get("admin.motDePasse"));
    }
}
