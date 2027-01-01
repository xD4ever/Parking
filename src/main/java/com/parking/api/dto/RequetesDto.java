package com.parking.api.dto;

import com.parking.modele.parking.StatutValidation;
import com.parking.modele.parking.TypePlace;
import com.parking.modele.utilisateur.TypeVehicule;

import java.time.OffsetDateTime;

/**
 * Corps JSON reçus du front (une classe record par requête).
 * Les noms des champs sont exactement les clés JSON (camelCase).
 */
public final class RequetesDto {
    private RequetesDto() {
    }

    public record Inscription(String nom, String prenom, String email, String telephone, String motDePasse, String role) {
    }

    public record SuppressionCompte(String motDePasse) {
    }

    public record Connexion(String email, String motDePasse) {
    }

    public record NouveauVehicule(String immatriculation, String marque, String modele, TypeVehicule typeVehicule) {
    }

    /**
     * placeId (place choisie) OU parkingId (place attribuée par le serveur). choixPlace = true : le conducteur a
     * choisi sa place sur le plan du parking, le supplément est ajouté au prix (avec placeId).
     */
    public record NouvelleReservation(Integer placeId, Integer parkingId, String immatriculation, OffsetDateTime debut,
                                      Integer dureeHeures, Boolean choixPlace) {
    }

    public record Paiement(String modePaiement) {
    }

    public record NouveauParking(String nom, String adresse, Double latitude, Double longitude) {
    }

    /** Pour créer une place : soit parkingId (parking existant), soit nouveauParking. */
    public record Place(Integer parkingId, NouveauParking nouveauParking, String numero, TypePlace typePlace,
                        Long tarifHoraireCentimes, Boolean actif) {
    }

    public record NouvelleDisponibilite(OffsetDateTime debut, OffsetDateTime fin, Boolean recurrente) {
    }

    public record Validation(StatutValidation decision) {
    }
}
