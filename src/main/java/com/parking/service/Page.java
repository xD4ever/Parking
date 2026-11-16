package com.parking.service;

import java.util.List;
import java.util.function.Function;

/** Une page de résultats : page commence à 1. */
public record Page<T>(List<T> elements, int page, int taille, long total) {

    public <R> Page<R> map(Function<T, R> conversion) {
        return new Page<>(elements.stream().map(conversion).toList(), page, taille, total);
    }

    /** Vérifie et corrige les paramètres de pagination reçus du front. */
    public static int[] verifier(Integer page, Integer taille) {
        int p = page == null ? 1 : page;
        int t = taille == null ? 20 : taille;
        if (p < 1 || t < 1 || t > 100) {
            throw ErreurMetier.invalide("PAGINATION_INVALIDE", "page doit être >= 1 et taille entre 1 et 100");
        }
        return new int[]{p, t};
    }

    /** Découpe une liste déjà chargée en mémoire. */
    public static <T> Page<T> decouper(List<T> tout, int page, int taille) {
        int debut = Math.min((page - 1) * taille, tout.size());
        int fin = Math.min(debut + taille, tout.size());
        return new Page<>(tout.subList(debut, fin), page, taille, tout.size());
    }
}
