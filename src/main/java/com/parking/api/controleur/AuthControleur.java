package com.parking.api.controleur;

import com.parking.api.Securite;
import com.parking.api.dto.ReponsesDto.Authentification;
import com.parking.api.dto.ReponsesDto.UtilisateurDto;
import com.parking.api.dto.ReponsesDto.VehiculeDto;
import com.parking.api.dto.RequetesDto;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.securite.JwtService;
import com.parking.service.AuthService;
import com.parking.service.CompteService;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.time.ZoneOffset;

import static com.parking.api.OutilsHttp.corps;

/** Routes /auth (public) et /moi (compte connecté). Responsable : Malek */
public class AuthControleur {
    private final AuthService authService;
    private final CompteService compteService;
    private final JwtService jwtService;
    private final Securite securite;

    public AuthControleur(AuthService authService, CompteService compteService, JwtService jwtService, Securite securite) {
        this.authService = authService;
        this.compteService = compteService;
        this.jwtService = jwtService;
        this.securite = securite;
    }

    public void enregistrer(Javalin app, String prefixe) {
        app.post(prefixe + "/auth/inscription", this::inscription);
        app.post(prefixe + "/auth/connexion", this::connexion);
        app.get(prefixe + "/moi", this::moi);
        app.get(prefixe + "/moi/vehicules", this::mesVehicules);
        app.post(prefixe + "/moi/vehicules", this::ajouterVehicule);
        app.delete(prefixe + "/moi/vehicules/{immatriculation}", this::supprimerVehicule);
    }

    private void inscription(Context ctx) {
        RequetesDto.Inscription r = corps(ctx, RequetesDto.Inscription.class);
        Utilisateur u = authService.inscription(r.nom(), r.prenom(), r.email(), r.motDePasse(), r.telephone(), r.role());
        ctx.status(201).json(jeton(u));
    }

    private void connexion(Context ctx) {
        RequetesDto.Connexion r = corps(ctx, RequetesDto.Connexion.class);
        Utilisateur u = authService.connexion(r.email(), r.motDePasse());
        ctx.json(jeton(u));
    }

    private void moi(Context ctx) {
        ctx.json(UtilisateurDto.depuis(securite.connecte(ctx)));
    }

    private void mesVehicules(Context ctx) {
        Utilisateur u = securite.connecte(ctx);
        ctx.json(compteService.mesVehicules(u).stream().map(VehiculeDto::depuis).toList());
    }

    private void ajouterVehicule(Context ctx) {
        Utilisateur u = securite.connecte(ctx);
        RequetesDto.NouveauVehicule r = corps(ctx, RequetesDto.NouveauVehicule.class);
        ctx.status(201).json(VehiculeDto.depuis(
                compteService.ajouterVehicule(u, r.immatriculation(), r.marque(), r.modele(), r.typeVehicule())));
    }

    private void supprimerVehicule(Context ctx) {
        Utilisateur u = securite.connecte(ctx);
        compteService.supprimerVehicule(u, ctx.pathParam("immatriculation"));
        ctx.status(204);
    }

    private Authentification jeton(Utilisateur u) {
        return new Authentification(jwtService.creerJeton(u), jwtService.expiration().atOffset(ZoneOffset.UTC),
                UtilisateurDto.depuis(u));
    }
}
