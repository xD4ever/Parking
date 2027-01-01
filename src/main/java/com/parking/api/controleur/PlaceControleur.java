package com.parking.api.controleur;

import com.parking.api.dto.ReponsesDto.*;
import com.parking.modele.parking.Parking;
import com.parking.modele.parking.TypePlace;
import com.parking.modele.utilisateur.TypeVehicule;
import com.parking.service.Page;
import com.parking.service.RechercheService;
import com.parking.util.Conversion;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.time.LocalDateTime;
import java.util.List;

import static com.parking.api.OutilsHttp.*;

/** Routes publiques (sans compte) : recherche et consultation. Responsable : Mohamed */
public class PlaceControleur {
    private final RechercheService rechercheService;
    private final long supplementChoixPlaceCentimes;

    public PlaceControleur(RechercheService rechercheService, long supplementChoixPlaceCentimes) {
        this.rechercheService = rechercheService;
        this.supplementChoixPlaceCentimes = supplementChoixPlaceCentimes;
    }

    public void enregistrer(Javalin app, String prefixe) {
        app.get(prefixe + "/places/recherche", this::rechercher);
        app.get(prefixe + "/places/{id}", this::detailPlace);
        // /parkings/recherche avant /parkings/{id}
        app.get(prefixe + "/parkings/recherche", this::rechercherParkings);
        app.get(prefixe + "/parkings/{id}", this::detailParking);
        app.get(prefixe + "/parkings/{id}/disponibilite", this::disponibiliteParking);
    }

    /** GET /parkings/recherche : mêmes paramètres que /places/recherche, un résultat par parking. */
    private void rechercherParkings(Context ctx) {
        LocalDateTime debut = date(ctx, "debut");
        Integer duree = entier(ctx, "dureeHeures");
        TypeVehicule type = enumeration(TypeVehicule.class, ctx.queryParam("typeVehicule"), "typeVehicule");
        int[] pagination = Page.verifier(entier(ctx, "page"), entier(ctx, "taille"));
        List<ParkingResultatDto> dtos = rechercheService.chercherParkings(
                        decimal(ctx, "lat"), decimal(ctx, "lng"), decimal(ctx, "rayonKm"), ctx.queryParam("zone"),
                        debut, duree == null ? 0 : duree, type).stream()
                .map(r -> new ParkingResultatDto(ParkingDto.depuis(r.parking()), r.distanceMetres(), r.placesLibres(),
                        PlaceDto.depuis(r.placeAttribuee()), Conversion.versCentimes(r.placeAttribuee().getTarifHoraire()),
                        r.prixTotalCentimes(), r.rechargeDisponible()))
                .toList();
        ctx.json(Page.decouper(dtos, pagination[0], pagination[1]));
    }

    /** GET /parkings/{id}/disponibilite?debut=&dureeHeures=&typeVehicule= : plan du parking sur le créneau. */
    private void disponibiliteParking(Context ctx) {
        LocalDateTime debut = date(ctx, "debut");
        Integer duree = entier(ctx, "dureeHeures");
        TypeVehicule type = enumeration(TypeVehicule.class, ctx.queryParam("typeVehicule"), "typeVehicule");
        RechercheService.DisponibiliteParking d = rechercheService.disponibiliteParking(
                entierChemin(ctx, "id"), debut, duree == null ? 0 : duree, type);
        List<EtatPlaceDto> places = d.places().stream().map(e -> new EtatPlaceDto(e.place().getIdPlace(), e.place().getNumero(),
                e.place().getTypePlace().name(), Conversion.versCentimes(e.place().getTarifHoraire()), e.libre(), e.compatible())).toList();
        ctx.json(new DisponibiliteParkingDto(ParkingDto.depuis(d.parking()), places, d.placesLibres(),
                d.placeAttribuee() == null ? null : PlaceDto.depuis(d.placeAttribuee()),
                d.placeAttribuee() == null ? null : d.prixTotalCentimes(), d.rechargeDisponible(), supplementChoixPlaceCentimes));
    }

    /** GET /places/recherche?lat=&lng=&rayonKm=&zone=&debut=&dureeHeures=&typeVehicule=&page=&taille= */
    private void rechercher(Context ctx) {
        LocalDateTime debut = date(ctx, "debut");
        Integer duree = entier(ctx, "dureeHeures");
        TypeVehicule type = enumeration(TypeVehicule.class, ctx.queryParam("typeVehicule"), "typeVehicule");
        int[] pagination = Page.verifier(entier(ctx, "page"), entier(ctx, "taille"));

        List<RechercheService.Resultat> resultats = rechercheService.chercher(
                decimal(ctx, "lat"), decimal(ctx, "lng"), decimal(ctx, "rayonKm"), ctx.queryParam("zone"),
                debut, duree == null ? 0 : duree, type);

        List<ResultatRechercheDto> dtos = resultats.stream().map(r -> new ResultatRechercheDto(
                PlaceDto.depuis(r.place()), r.distanceMetres(), r.prixTotalCentimes(),
                type == TypeVehicule.ELECTRIQUE && r.place().getTypePlace() == TypePlace.ELECTRIQUE)).toList();
        ctx.json(Page.decouper(dtos, pagination[0], pagination[1]));
    }

    private void detailPlace(Context ctx) {
        RechercheService.DetailPlace d = rechercheService.detailPlace(entierChemin(ctx, "id"));
        ctx.json(new PlaceDetailDto(PlaceDto.depuis(d.place()),
                d.disponibilites().stream().map(DisponibiliteDto::depuis).toList(),
                d.occupees().stream().map(CreneauDto::depuis).toList()));
    }

    private void detailParking(Context ctx) {
        Parking p = rechercheService.parking(entierChemin(ctx, "id"));
        ctx.json(new ParkingDetailDto(ParkingDto.depuis(p), p.getPlaces().stream().map(PlaceDto::depuis).toList()));
    }
}
