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
}
