package com.parking.modele.parking;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// Responsable : Mohamed
public class Disponibilite {
    private int idDisponibilite;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private boolean recurrente;
    private PlaceParking place;

    public Disponibilite() {
    }

    public Disponibilite(int idDisponibilite, LocalDateTime dateDebut, LocalDateTime dateFin, boolean recurrente, PlaceParking place) {
        this.idDisponibilite = idDisponibilite;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.recurrente = recurrente;
        this.place = place;
    }

    public boolean chevauche(LocalDateTime debut, LocalDateTime fin) {
        if (debut == null || fin == null || this.dateDebut == null || this.dateFin == null) {
            return false;
        }
        if (!recurrente) {
            return debut.isBefore(this.dateFin) && fin.isAfter(this.dateDebut);
        }
        for (LocalDateTime[] occ : occurrences(debut, fin)) {
            if (debut.isBefore(occ[1]) && fin.isAfter(occ[0])) {
                return true;
            }
        }
        return false;
    }

    /** Vrai si ce créneau (ou une de ses occurrences hebdomadaires) contient entièrement [debut, fin]. */
    public boolean couvre(LocalDateTime debut, LocalDateTime fin) {
        return couvrent(List.of(this), debut, fin);
    }

    /**
     * Occurrences concrètes de ce créneau qui touchent la fenêtre [debut, fin].
     * Un créneau récurrent se répète toutes les semaines à partir de dateDebut.
     */
    public List<LocalDateTime[]> occurrences(LocalDateTime debut, LocalDateTime fin) {
        List<LocalDateTime[]> res = new ArrayList<>();
        if (dateDebut == null || dateFin == null || debut == null || fin == null) {
            return res;
        }
        if (!recurrente) {
            res.add(new LocalDateTime[]{dateDebut, dateFin});
            return res;
        }
        Duration longueur = Duration.between(dateDebut, dateFin);
        // première occurrence susceptible de toucher la fenêtre (une semaine avant pour les créneaux à cheval)
        long semaines = Math.max(0, ChronoUnit.WEEKS.between(dateDebut, debut) - 1);
        LocalDateTime occ = dateDebut.plusWeeks(semaines);
        while (occ.isBefore(fin)) {
            LocalDateTime occFin = occ.plus(longueur);
            if (occFin.isAfter(debut)) {
                res.add(new LocalDateTime[]{occ, occFin});
            }
            occ = occ.plusWeeks(1);
        }
        return res;
    }

    /**
     * Vrai si l'union des créneaux couvre entièrement [debut, fin].
     * Exemple : 08h-10h + 10h-12h couvrent une réservation 09h-11h.
     */
    public static boolean couvrent(List<Disponibilite> disponibilites, LocalDateTime debut, LocalDateTime fin) {
        if (disponibilites == null || debut == null || fin == null || !fin.isAfter(debut)) {
            return false;
        }
        List<LocalDateTime[]> intervalles = new ArrayList<>();
        for (Disponibilite d : disponibilites) {
            intervalles.addAll(d.occurrences(debut, fin));
        }
        intervalles.sort(Comparator.comparing(i -> i[0]));
        LocalDateTime curseur = debut;
        for (LocalDateTime[] i : intervalles) {
            if (i[0].isAfter(curseur)) {
                return false; // trou dans la couverture
            }
            if (i[1].isAfter(curseur)) {
                curseur = i[1];
            }
            if (!curseur.isBefore(fin)) {
                return true;
            }
        }
        return !curseur.isBefore(fin);
    }

    // Getters et Setters
    public int getIdDisponibilite() {
        return idDisponibilite;
    }

    public void setIdDisponibilite(int idDisponibilite) {
        this.idDisponibilite = idDisponibilite;
    }

    public LocalDateTime getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDateTime dateDebut) {
        this.dateDebut = dateDebut;
    }

    public LocalDateTime getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDateTime dateFin) {
        this.dateFin = dateFin;
    }

    public boolean isRecurrente() {
        return recurrente;
    }

    public void setRecurrente(boolean recurrente) {
        this.recurrente = recurrente;
    }

    public PlaceParking getPlace() {
        return place;
    }

    public void setPlace(PlaceParking place) {
        this.place = place;
    }
}
