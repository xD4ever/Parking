package com.parking.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * Conversions centralisées pour éviter les erreurs :
 *  - dates : les modèles utilisent LocalDateTime dans le fuseau de l'application (Europe/Paris),
 *            la base stocke des TIMESTAMPTZ, l'API échange de l'ISO 8601 avec décalage ;
 *  - montants : les modèles utilisent des euros (double), l'API des centimes (long).
 */
public final class Conversion {
    private static ZoneId fuseau = ZoneId.of("Europe/Paris");

    private Conversion() {
    }

    public static void setFuseau(ZoneId zone) {
        fuseau = zone;
    }

    public static ZoneId fuseau() {
        return fuseau;
    }

    // ---------- Dates ----------

    public static OffsetDateTime versOffset(LocalDateTime date) {
        return date == null ? null : date.atZone(fuseau).toOffsetDateTime();
    }

    public static LocalDateTime versLocal(OffsetDateTime date) {
        return date == null ? null : date.atZoneSameInstant(fuseau).toLocalDateTime();
    }

    /** Lit une colonne TIMESTAMPTZ et la convertit dans le fuseau de l'application. */
    public static LocalDateTime lireDate(ResultSet rs, String colonne) throws SQLException {
        return versLocal(rs.getObject(colonne, OffsetDateTime.class));
    }

    public static LocalDateTime maintenant() {
        return LocalDateTime.now(fuseau);
    }

    // ---------- Montants ----------

    public static long versCentimes(double euros) {
        return Math.round(euros * 100);
    }

    public static double versEuros(long centimes) {
        return centimes / 100.0;
    }

    /** Valeur à écrire dans une colonne NUMERIC(10,2). */
    public static BigDecimal versNumeric(double euros) {
        return BigDecimal.valueOf(euros).setScale(2, RoundingMode.HALF_UP);
    }
}
