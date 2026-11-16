package com.parking.api;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.parking.service.ErreurMetier;
import com.parking.util.Conversion;
import io.javalin.http.Context;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;

/** Petits outils pour lire proprement les requêtes HTTP (corps JSON, paramètres). */
public final class OutilsHttp {
    public static final ObjectMapper JSON = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    private OutilsHttp() {
    }

    /** Lit le corps JSON ; renvoie 400 CORPS_INVALIDE s'il est absent ou mal formé. */
    public static <T> T corps(Context ctx, Class<T> type) {
        try {
            T valeur = JSON.readValue(ctx.body(), type);
            if (valeur == null) {
                throw new IllegalArgumentException();
            }
            return valeur;
        } catch (Exception e) {
            throw ErreurMetier.invalide("CORPS_INVALIDE", "Corps JSON absent ou invalide");
        }
    }

    public static int entierChemin(Context ctx, String nom) {
        try {
            return Integer.parseInt(ctx.pathParam(nom));
        } catch (NumberFormatException e) {
            throw ErreurMetier.invalide("PARAMETRE_INVALIDE", "Paramètre " + nom + " invalide");
        }
    }

    public static Integer entier(Context ctx, String nom) {
        String v = ctx.queryParam(nom);
        if (v == null || v.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            throw ErreurMetier.invalide("PARAMETRE_INVALIDE", "Paramètre " + nom + " : nombre entier attendu");
        }
    }

    public static Double decimal(Context ctx, String nom) {
        String v = ctx.queryParam(nom);
        if (v == null || v.isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(v.trim());
        } catch (NumberFormatException e) {
            throw ErreurMetier.invalide("PARAMETRE_INVALIDE", "Paramètre " + nom + " : nombre attendu");
        }
    }

    /** Date ISO 8601 avec décalage (ex : 2026-11-05T14:00:00+01:00), convertie dans le fuseau de l'application. */
    public static LocalDateTime date(Context ctx, String nom) {
        String v = ctx.queryParam(nom);
        if (v == null || v.isBlank()) {
            return null;
        }
        // un "+" non encodé dans l'URL arrive sous forme d'espace
        return date(v.trim().replace(' ', '+'), nom);
    }

    public static LocalDateTime date(String valeur, String nom) {
        try {
            return Conversion.versLocal(OffsetDateTime.parse(valeur));
        } catch (Exception e) {
            throw ErreurMetier.invalide("DATE_INVALIDE", "Paramètre " + nom + " : date ISO 8601 avec fuseau attendue (ex : 2026-11-05T14:00:00+01:00)");
        }
    }

    public static <E extends Enum<E>> E enumeration(Class<E> type, String valeur, String nom) {
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, valeur.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw ErreurMetier.invalide("PARAMETRE_INVALIDE", "Valeur invalide pour " + nom + " : " + valeur);
        }
    }
}
