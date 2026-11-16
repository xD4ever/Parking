package com.parking.modele.reservation;

// Responsable : Mohamed
public enum StatutReservation {
    EN_ATTENTE,
    CONFIRMEE,
    ANNULEE,
    TERMINEE;

    /** Une réservation "active" bloque la place (et le véhicule) sur son créneau. */
    public boolean estActive() {
        return this == EN_ATTENTE || this == CONFIRMEE;
    }
}
