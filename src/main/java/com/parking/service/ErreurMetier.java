package com.parking.service;

import java.util.Map;

/**
 * Erreur métier renvoyée au front sous la forme { "code": ..., "message": ..., "details": ... }.
 * Chaque erreur porte directement son statut HTTP pour rester simple à lire.
 */
public class ErreurMetier extends RuntimeException {
    private final int statutHttp;
    private final String code;
    private final Map<String, Object> details;

    public ErreurMetier(int statutHttp, String code, String message, Map<String, Object> details) {
        super(message);
        this.statutHttp = statutHttp;
        this.code = code;
        this.details = details == null ? Map.of() : details;
    }

    /** 400 : requête mal formée (champ manquant, format invalide). */
    public static ErreurMetier invalide(String code, String message) {
        return new ErreurMetier(400, code, message, null);
    }

    /** 401 : pas connecté ou identifiants faux. */
    public static ErreurMetier nonAuthentifie(String code, String message) {
        return new ErreurMetier(401, code, message, null);
    }

    /** 403 : connecté mais pas le droit. */
    public static ErreurMetier interdit(String message) {
        return new ErreurMetier(403, "ACCES_INTERDIT", message, null);
    }

    /** 404 : ressource absente. */
    public static ErreurMetier introuvable(String code, String message) {
        return new ErreurMetier(404, code, message, null);
    }

    /** 409 : conflit avec l'état actuel (place déjà réservée, email déjà pris...). */
    public static ErreurMetier conflit(String code, String message, Map<String, Object> details) {
        return new ErreurMetier(409, code, message, details);
    }

    /** 422 : requête correcte mais refusée par une règle métier. */
    public static ErreurMetier regle(String code, String message) {
        return new ErreurMetier(422, code, message, null);
    }

    public static ErreurMetier regle(String code, String message, Map<String, Object> details) {
        return new ErreurMetier(422, code, message, details);
    }

    public int getStatutHttp() {
        return statutHttp;
    }

    public String getCode() {
        return code;
    }

    public Map<String, Object> getDetails() {
        return details;
    }
}
