package com.parking.api.controleur;

import com.parking.api.Securite;
import com.parking.api.dto.ReponsesDto.PlaceDto;
import com.parking.api.dto.ReponsesDto.UtilisateurDto;
import com.parking.api.dto.RequetesDto;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.service.AdminService;
import com.parking.service.Page;
import io.javalin.Javalin;
import io.javalin.http.Context;

import static com.parking.api.OutilsHttp.*;

/** Routes d'administration (rôle ADMIN obligatoire). Responsable : Malek */
public class AdminControleur {
    private final AdminService adminService;
    private final Securite securite;

    public AdminControleur(AdminService adminService, Securite securite) {
        this.adminService = adminService;
        this.securite = securite;
    }

    public void enregistrer(Javalin app, String prefixe) {
        app.get(prefixe + "/admin/places", this::places);
        app.post(prefixe + "/admin/places/{id}/validation", this::valider);
        app.get(prefixe + "/admin/utilisateurs", this::utilisateurs);
        app.delete(prefixe + "/admin/utilisateurs/{id}", this::supprimerUtilisateur);
        app.get(prefixe + "/admin/statistiques", this::statistiques);
    }

    /** GET /admin/places?aValider=true&page=&taille= */
    private void places(Context ctx) {
        securite.avecRole(ctx, "ADMIN");
        boolean aValider = "true".equalsIgnoreCase(ctx.queryParam("aValider"));
        int[] p = Page.verifier(entier(ctx, "page"), entier(ctx, "taille"));
        ctx.json(Page.decouper(adminService.places(aValider).stream().map(PlaceDto::depuis).toList(), p[0], p[1]));
    }

    private void valider(Context ctx) {
        securite.avecRole(ctx, "ADMIN");
        RequetesDto.Validation r = corps(ctx, RequetesDto.Validation.class);
        ctx.json(PlaceDto.depuis(adminService.validerPlace(entierChemin(ctx, "id"), r.decision())));
    }

    private void utilisateurs(Context ctx) {
        securite.avecRole(ctx, "ADMIN");
        int[] p = Page.verifier(entier(ctx, "page"), entier(ctx, "taille"));
        ctx.json(adminService.utilisateurs(p[0], p[1]).map(UtilisateurDto::depuis));
    }

    private void supprimerUtilisateur(Context ctx) {
        Utilisateur admin = securite.avecRole(ctx, "ADMIN");
        adminService.supprimerUtilisateur(admin, entierChemin(ctx, "id"));
        ctx.status(204);
    }

    private void statistiques(Context ctx) {
        securite.avecRole(ctx, "ADMIN");
        ctx.json(adminService.statistiques());
    }
}
