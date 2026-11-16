package com.parking.api.controleur;

import com.parking.api.Securite;
import com.parking.api.dto.ReponsesDto.*;
import com.parking.api.dto.RequetesDto;
import com.parking.modele.parking.Disponibilite;
import com.parking.modele.parking.Parking;
import com.parking.modele.parking.PlaceParking;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.service.ErreurMetier;
import com.parking.service.LoueurService;
import com.parking.util.Conversion;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.util.List;

import static com.parking.api.OutilsHttp.corps;
import static com.parking.api.OutilsHttp.entierChemin;

/**
 * Espace loueur. Tout utilisateur connecté peut publier une place (il devient alors LOUEUR) ;
 * les autres routes demandent le rôle LOUEUR. Responsable : Mohamed
 */
public class LoueurControleur {
    private final LoueurService loueurService;
    private final Securite securite;

    public LoueurControleur(LoueurService loueurService, Securite securite) {
        this.loueurService = loueurService;
        this.securite = securite;
    }

    public void enregistrer(Javalin app, String prefixe) {
        app.post(prefixe + "/loueur/places", this::creerPlace);
        app.get(prefixe + "/loueur/places", this::mesPlaces);
        app.put(prefixe + "/loueur/places/{id}", this::modifierPlace);
        app.post(prefixe + "/loueur/places/{id}/disponibilites", this::ajouterDisponibilite);
        app.delete(prefixe + "/loueur/places/{id}/disponibilites/{idDisponibilite}", this::supprimerDisponibilite);
        app.get(prefixe + "/loueur/parkings", this::mesParkings);
        app.get(prefixe + "/loueur/revenus", this::revenus);
    }

    private Utilisateur loueur(Context ctx) {
        return securite.avecRole(ctx, "LOUEUR", "ADMIN");
    }

    private void creerPlace(Context ctx) {
        Utilisateur u = securite.connecte(ctx);
        RequetesDto.Place r = corps(ctx, RequetesDto.Place.class);
        Parking nouveau = null;
        if (r.nouveauParking() != null) {
            RequetesDto.NouveauParking np = r.nouveauParking();
            if (np.latitude() == null || np.longitude() == null) {
                throw ErreurMetier.invalide("POSITION_INVALIDE", "latitude et longitude du parking sont obligatoires");
            }
            nouveau = new Parking(0, np.nom(), np.adresse(), np.latitude(), np.longitude());
        }
        PlaceParking place = loueurService.creerPlace(u, r.parkingId(), nouveau, r.numero(), r.typePlace(), euros(r.tarifHoraireCentimes()));
        ctx.status(201).json(PlaceDto.depuis(place));
    }

    private void modifierPlace(Context ctx) {
        Utilisateur u = loueur(ctx);
        RequetesDto.Place r = corps(ctx, RequetesDto.Place.class);
        PlaceParking place = loueurService.modifierPlace(u, entierChemin(ctx, "id"), r.numero(), r.typePlace(),
                euros(r.tarifHoraireCentimes()), r.actif());
        ctx.json(PlaceDto.depuis(place));
    }

    private void mesPlaces(Context ctx) {
        Utilisateur u = loueur(ctx);
        ctx.json(loueurService.mesPlaces(u).stream().map(p -> new PlaceLoueurDto(PlaceDto.depuis(p),
                p.getDisponibilites().stream().map(DisponibiliteDto::depuis).toList())).toList());
    }

    private void ajouterDisponibilite(Context ctx) {
        Utilisateur u = loueur(ctx);
        RequetesDto.NouvelleDisponibilite r = corps(ctx, RequetesDto.NouvelleDisponibilite.class);
        Disponibilite d = loueurService.ajouterDisponibilite(u, entierChemin(ctx, "id"),
                Conversion.versLocal(r.debut()), Conversion.versLocal(r.fin()), Boolean.TRUE.equals(r.recurrente()));
        ctx.status(201).json(DisponibiliteDto.depuis(d));
    }

    private void supprimerDisponibilite(Context ctx) {
        Utilisateur u = loueur(ctx);
        loueurService.supprimerDisponibilite(u, entierChemin(ctx, "id"), entierChemin(ctx, "idDisponibilite"));
        ctx.status(204);
    }

    private void mesParkings(Context ctx) {
        Utilisateur u = securite.connecte(ctx);
        ctx.json(loueurService.mesParkings(u).stream().map(ParkingDto::depuis).toList());
    }

    private void revenus(Context ctx) {
        LoueurService.Revenus r = loueurService.revenus(loueur(ctx));
        List<RevenuMoisDto> parMois = r.parMoisCentimes().entrySet().stream()
                .map(e -> new RevenuMoisDto(e.getKey(), e.getValue())).toList();
        ctx.json(new RevenusDto(r.totalCentimes(), r.ceMoisCentimes(), r.reservationsAVenir(), parMois));
    }

    private static Double euros(Long centimes) {
        return centimes == null ? null : Conversion.versEuros(centimes);
    }
}
