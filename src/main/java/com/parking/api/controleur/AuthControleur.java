package com.parking.api.controleur;

import com.parking.api.LimiteurTentatives;
import com.parking.api.Securite;
import com.parking.api.dto.ReponsesDto.Authentification;
import com.parking.api.dto.ReponsesDto.UtilisateurDto;
import com.parking.api.dto.ReponsesDto.VehiculeDto;
import com.parking.api.dto.RequetesDto;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.securite.JwtService;
import com.parking.service.AuthService;
import com.parking.service.CompteService;
import com.parking.service.ErreurMetier;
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
    /** Connexions ratées par email, connexions ratées par adresse IP, inscriptions par adresse IP. */
    private final LimiteurTentatives echecsParEmail;
    private final LimiteurTentatives echecsParIp;
    private final LimiteurTentatives inscriptionsParIp;
    /** Vrai derrière un proxy (Caddy...) : l'adresse du client est lue dans X-Forwarded-For. */
    private final boolean derriereProxy;

    public AuthControleur(AuthService authService, CompteService compteService, JwtService jwtService, Securite securite,
                          LimiteurTentatives echecsParEmail, LimiteurTentatives echecsParIp,
                          LimiteurTentatives inscriptionsParIp, boolean derriereProxy) {
        this.authService = authService;
        this.compteService = compteService;
        this.jwtService = jwtService;
        this.securite = securite;
        this.echecsParEmail = echecsParEmail;
        this.echecsParIp = echecsParIp;
        this.inscriptionsParIp = inscriptionsParIp;
        this.derriereProxy = derriereProxy;
    }

    public void enregistrer(Javalin app, String prefixe) {
        app.post(prefixe + "/auth/inscription", this::inscription);
        app.post(prefixe + "/auth/connexion", this::connexion);
        app.get(prefixe + "/moi", this::moi);
        app.post(prefixe + "/moi/suppression", this::supprimerMonCompte);
        app.get(prefixe + "/moi/vehicules", this::mesVehicules);
        app.post(prefixe + "/moi/vehicules", this::ajouterVehicule);
        app.delete(prefixe + "/moi/vehicules/{immatriculation}", this::supprimerVehicule);
    }

    private void inscription(Context ctx) {
        String ip = "ip:" + ipClient(ctx);
        inscriptionsParIp.verifier(ip);
        inscriptionsParIp.enregistrer(ip);
        RequetesDto.Inscription r = corps(ctx, RequetesDto.Inscription.class);
        Utilisateur u = authService.inscription(r.nom(), r.prenom(), r.email(), r.motDePasse(), r.telephone(), r.role());
        ctx.status(201).json(jeton(u));
    }

    /** Connexion, bloquée après trop d'échecs pour un même email ou une même adresse IP (force brute). */
    private void connexion(Context ctx) {
        RequetesDto.Connexion r = corps(ctx, RequetesDto.Connexion.class);
        String email = "email:" + AuthService.normaliser(r.email());
        String ip = "ip:" + ipClient(ctx);
        echecsParEmail.verifier(email);
        echecsParIp.verifier(ip);
        Utilisateur u;
        try {
            u = authService.connexion(r.email(), r.motDePasse());
        } catch (ErreurMetier e) {
            echecsParEmail.enregistrer(email);
            echecsParIp.enregistrer(ip);
            throw e;
        }
        echecsParEmail.reinitialiser(email);
        ctx.json(jeton(u));
    }

    /** POST /moi/suppression { motDePasse } : supprime son compte et toutes ses données. */
    private void supprimerMonCompte(Context ctx) {
        Utilisateur u = securite.connecte(ctx);
        RequetesDto.SuppressionCompte r = corps(ctx, RequetesDto.SuppressionCompte.class);
        authService.supprimerMonCompte(u, r.motDePasse());
        ctx.status(204);
    }

    /**
     * Adresse du client. Derrière un proxy, c'est la dernière adresse de X-Forwarded-For (celle ajoutée par
     * notre proxy) : les précédentes peuvent être inventées par le client. Sans proxy, on ignore cet en-tête.
     */
    private String ipClient(Context ctx) {
        String transmis = ctx.header("X-Forwarded-For");
        if (derriereProxy && transmis != null && !transmis.isBlank()) {
            String[] adresses = transmis.split(",");
            return adresses[adresses.length - 1].trim();
        }
        return ctx.ip();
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
