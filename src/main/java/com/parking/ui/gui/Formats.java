package com.parking.ui.gui;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/** Mise en forme des dates et des montants à la française, comme sur les maquettes. */
public final class Formats {
    private static final Locale FR = Locale.FRANCE;

    private Formats() {
    }

    /** 750 -> « 7,50 € » */
    public static String euros(long centimes) {
        return String.format(FR, "%,.2f €", centimes / 100.0).replace(' ', ' ').replace(' ', ' ');
    }

    /** « Jeu. 5 nov. · 14:00 » */
    public static String jourHeure(LocalDateTime d) {
        return jour(d) + " · " + heure(d);
    }

    /** « Jeu. 5 nov. · 14:00 → 17:00 » */
    public static String creneau(LocalDateTime debut, int heures) {
        return jourHeure(debut) + " → " + heure(debut.plusHours(heures));
    }

    /** « Jeu. 5 nov. » */
    public static String jour(LocalDateTime d) {
        String j = d.getDayOfWeek().getDisplayName(TextStyle.SHORT, FR);
        String m = d.getMonth().getDisplayName(TextStyle.SHORT, FR);
        return Character.toUpperCase(j.charAt(0)) + j.substring(1) + " " + d.getDayOfMonth() + " " + m;
    }

    public static String heure(LocalDateTime d) {
        return d.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    /** « octobre 2026 » */
    public static String moisAnnee(LocalDateTime d) {
        return d.getMonth().getDisplayName(TextStyle.FULL, FR) + " " + d.getYear();
    }

    /** « Jeu. 5 nov. · 14:00 → 17:00 », ou « Jeu. 5 nov. · 22:00 → Ven. 6 nov. · 02:00 » sur deux jours. */
    public static String creneau(LocalDateTime debut, LocalDateTime fin) {
        if (fin.toLocalDate().equals(debut.toLocalDate())) {
            return jourHeure(debut) + " → " + heure(fin);
        }
        if (fin.toLocalTime().equals(java.time.LocalTime.MIDNIGHT) && fin.toLocalDate().equals(debut.toLocalDate().plusDays(1))) {
            return jourHeure(debut) + " → 24:00";
        }
        return jourHeure(debut) + " → " + jourHeure(fin);
    }

    /** « 05/11/2026 à 14:00 » */
    public static String dateHeure(LocalDateTime d) {
        return d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm"));
    }

    /** « 05/11/2026 » */
    public static String date(LocalDateTime d) {
        return d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    /** 250 -> « 2,50 €/h » */
    public static String tarif(long centimesParHeure) {
        return euros(centimesParHeure) + "/h";
    }

    /** Durée lisible : « 2 h 05 », « 45 min », « 3 j 4 h ». */
    public static String duree(java.time.Duration d) {
        long minutes = Math.max(0, d.toMinutes());
        if (minutes >= 24 * 60) {
            return (minutes / (24 * 60)) + " j " + (minutes % (24 * 60)) / 60 + " h";
        }
        if (minutes >= 60) {
            return String.format("%d h %02d", minutes / 60, minutes % 60);
        }
        return minutes + " min";
    }

    /** STANDARD -> « Standard », ELECTRIQUE -> « Électrique », CAMION -> « Camion ». */
    public static String typePlace(String type) {
        switch (type == null ? "" : type) {
            case "ELECTRIQUE":
                return "Électrique";
            case "CAMION":
                return "Camion";
            default:
                return "Standard";
        }
    }

    /** CONDUCTEUR -> « Conducteur », LOUEUR -> « Loueur », ADMIN -> « Administrateur ». */
    public static String role(String role) {
        switch (role == null ? "" : role) {
            case "LOUEUR":
                return "Loueur";
            case "ADMIN":
                return "Administrateur";
            default:
                return "Conducteur";
        }
    }

    /** CARTE_BANCAIRE -> « Carte bancaire »... */
    public static String modePaiement(String mode) {
        switch (mode == null ? "" : mode) {
            case "PAYPAL":
                return "PayPal";
            case "APPLE_PAY":
                return "Apple Pay";
            case "GOOGLE_PAY":
                return "Google Pay";
            default:
                return "Carte bancaire";
        }
    }
}
