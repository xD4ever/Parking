package com.parking.api.controleur;

import com.parking.api.Securite;
import com.parking.api.dto.ReponsesDto.ReservationDto;
import com.parking.api.dto.RequetesDto;
import com.parking.modele.reservation.Reservation;
import com.parking.modele.reservation.StatutReservation;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.service.ErreurMetier;
import com.parking.service.Page;
import com.parking.service.ReservationService;
import com.parking.util.Conversion;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.util.Map;

import static com.parking.api.OutilsHttp.*;

/** Routes de réservation du conducteur connecté. Responsable : Mohamed */
public class ReservationControleur {
    private final ReservationService reservationService;
    private final Securite securite;

    public ReservationControleur(ReservationService reservationService, Securite securite) {
        this.reservationService = reservationService;
        this.securite = securite;
    }

    public void enregistrer(Javalin app, String prefixe) {
        app.post(prefixe + "/reservations", this::creer);
        app.get(prefixe + "/reservations/{id}", this::detail);
        app.post(prefixe + "/reservations/{id}/paiement", this::payer);
        app.post(prefixe + "/reservations/{id}/annulation", this::annuler);
        app.get(prefixe + "/moi/reservations", this::mesReservations);
    }

    private void creer(Context ctx) {
        Utilisateur u = securite.connecte(ctx);
        RequetesDto.NouvelleReservation r = corps(ctx, RequetesDto.NouvelleReservation.class);
        if (r.placeId() == null || r.immatriculation() == null || r.debut() == null || r.dureeHeures() == null) {
            throw ErreurMetier.invalide("CHAMP_OBLIGATOIRE", "placeId, immatriculation, debut et dureeHeures sont obligatoires");
        }
        Reservation res = reservationService.creer(u, r.placeId(), r.immatriculation(),
                Conversion.versLocal(r.debut()), r.dureeHeures());
        ctx.status(201).json(dto(res));
    }

    private void detail(Context ctx) {
        Utilisateur u = securite.connecte(ctx);
        ctx.json(dto(reservationService.trouver(u, entierChemin(ctx, "id"))));
    }

    /** 200 si le paiement est accepté ; 422 PAIEMENT_REFUSE (avec la réservation ANNULEE) sinon. */
    private void payer(Context ctx) {
        Utilisateur u = securite.connecte(ctx);
        RequetesDto.Paiement r = corps(ctx, RequetesDto.Paiement.class);
        if (r.modePaiement() == null) {
            throw ErreurMetier.invalide("CHAMP_OBLIGATOIRE", "modePaiement est obligatoire");
        }
        ReservationService.ResultatPaiement resultat = reservationService.payer(u, entierChemin(ctx, "id"), r.modePaiement());
        if (!resultat.accepte()) {
            throw ErreurMetier.regle("PAIEMENT_REFUSE", "Paiement refusé par la banque : la réservation est annulée",
                    Map.of("reservation", dto(resultat.reservation())));
        }
        ctx.json(dto(resultat.reservation()));
    }

    private void annuler(Context ctx) {
        Utilisateur u = securite.connecte(ctx);
        ctx.json(dto(reservationService.annuler(u, entierChemin(ctx, "id"))));
    }

    /** GET /moi/reservations?statut=&page=&taille= */
    private void mesReservations(Context ctx) {
        Utilisateur u = securite.connecte(ctx);
        StatutReservation statut = enumeration(StatutReservation.class, ctx.queryParam("statut"), "statut");
        int[] p = Page.verifier(entier(ctx, "page"), entier(ctx, "taille"));
        ctx.json(reservationService.mesReservations(u, statut, p[0], p[1]).map(this::dto));
    }

    private ReservationDto dto(Reservation r) {
        return ReservationDto.depuis(r, reservationService.getMinutesAttente());
    }
}
