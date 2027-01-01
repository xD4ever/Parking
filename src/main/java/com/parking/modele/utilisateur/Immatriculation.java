package com.parking.modele.utilisateur;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Plaques d'immatriculation françaises, règle partagée par l'interface (contrôle de saisie) et l'API (contrôle final).
 *
 * - SIV, depuis 2009 : AB-123-CD. Lettres sans I, O ni U (confondues avec 1, 0 et V), numéro de 001 à 999,
 *   et « SS » interdit dans les deux blocs de lettres.
 * - FNI, ancien format encore en circulation : 123-ABC-45, 1234-AB-13, 12-ABC-2A. Numéro de 1 à 4 chiffres,
 *   2 ou 3 lettres, département (01 à 95, 2A, 2B, ou 971 à 976 pour l'outre-mer).
 *
 * La saisie est tolérante : minuscules, espaces, points ou aucun séparateur (« ab 123 cd », « AB123CD »)
 * sont ramenés à la forme enregistrée, avec des tirets (« AB-123-CD »).
 */
public final class Immatriculation {
    private static final String LETTRE_SIV = "[A-HJ-NP-TV-Z]";
    private static final Pattern SIV = Pattern.compile("^(" + LETTRE_SIV + "{2})-?(\\d{3})-?(" + LETTRE_SIV + "{2})$");
    private static final Pattern FNI = Pattern.compile("^(\\d{1,4})-?([A-Z]{2,3})-?(\\d{2,3}|2A|2B)$");

    public static final String MESSAGE = "Plaque française attendue : AB-123-CD (ou 123-ABC-45 pour une ancienne plaque)";

    private Immatriculation() {
    }

    /** Forme enregistrée (« ab 123 cd » -> « AB-123-CD »), ou null si ce n'est pas une plaque française valide. */
    public static String normaliser(String saisie) {
        if (saisie == null) {
            return null;
        }
        String s = saisie.trim().toUpperCase().replaceAll("[\\s._]+", "-").replaceAll("-{2,}", "-");

        Matcher siv = SIV.matcher(s);
        if (siv.matches()) {
            String debut = siv.group(1), numero = siv.group(2), fin = siv.group(3);
            if (numero.equals("000") || debut.equals("SS") || fin.equals("SS")) {
                return null;
            }
            return debut + "-" + numero + "-" + fin;
        }

        Matcher fni = FNI.matcher(s);
        if (fni.matches()) {
            String numero = fni.group(1), lettres = fni.group(2), departement = fni.group(3);
            if (Integer.parseInt(numero) == 0 || !departementValide(departement)) {
                return null;
            }
            return numero + "-" + lettres + "-" + departement;
        }
        return null;
    }

    public static boolean estValide(String saisie) {
        return normaliser(saisie) != null;
    }

    /** 01 à 95 (20 n'existe plus : Corse = 2A / 2B), et 971 à 976 pour l'outre-mer. */
    private static boolean departementValide(String d) {
        if (d.equals("2A") || d.equals("2B")) {
            return true;
        }
        int n = Integer.parseInt(d);
        return d.length() == 2 ? n >= 1 && n <= 95 && n != 20 : n >= 971 && n <= 976;
    }
}
