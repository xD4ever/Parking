package com.parking.securite;

import java.util.List;
import java.util.function.Predicate;

/**
 * Règle des mots de passe, partagée par l'API (contrôle final à l'inscription) et l'interface (contrôle en direct) :
 * au moins 16 caractères, avec une minuscule, une majuscule et un caractère spécial (ni lettre, ni chiffre, ni espace).
 * Elle s'applique aux nouveaux comptes, y compris l'administrateur créé au démarrage ; les comptes existants
 * peuvent toujours se connecter avec leur mot de passe actuel.
 */
public final class RegleMotDePasse {
    public static final int LONGUEUR_MIN = 16;

    /** Une exigence et le message affiché quand elle n'est pas remplie. */
    public record Exigence(Predicate<String> test, String message) {
    }

    public static final List<Exigence> EXIGENCES = List.of(
            new Exigence(m -> m.length() >= LONGUEUR_MIN, "Au moins " + LONGUEUR_MIN + " caractères"),
            new Exigence(m -> m.chars().anyMatch(Character::isLowerCase), "Au moins une lettre minuscule"),
            new Exigence(m -> m.chars().anyMatch(Character::isUpperCase), "Au moins une lettre majuscule"),
            new Exigence(m -> m.chars().anyMatch(c -> !Character.isLetterOrDigit(c) && !Character.isWhitespace(c)),
                    "Au moins un caractère spécial (! ? @ # - _ ...)"));

    /** Résumé affiché sous le champ et dans les erreurs de l'API. */
    public static final String DESCRIPTION = LONGUEUR_MIN + " caractères minimum, avec une minuscule, une majuscule "
            + "et un caractère spécial";

    private RegleMotDePasse() {
    }

    /** Message de la première exigence non remplie, ou null si le mot de passe est accepté. */
    public static String probleme(String motDePasse) {
        if (motDePasse == null) {
            return EXIGENCES.get(0).message();
        }
        for (Exigence e : EXIGENCES) {
            if (!e.test().test(motDePasse)) {
                return e.message();
            }
        }
        return null;
    }

    public static boolean estValide(String motDePasse) {
        return probleme(motDePasse) == null;
    }
}
