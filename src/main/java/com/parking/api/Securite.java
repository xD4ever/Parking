package com.parking.api;

import com.parking.modele.utilisateur.Utilisateur;
import com.parking.securite.JwtService;
import com.parking.service.AuthService;
import com.parking.service.ErreurMetier;
import io.javalin.http.Context;

import java.util.Arrays;

/**
 * Vérifie le jeton « Authorization: Bearer ... » et le rôle de l'utilisateur.
 * L'utilisateur est relu en base à chaque requête : un compte supprimé ou un rôle changé
 * est donc pris en compte immédiatement.
 * Responsable : Malek
 */
public class Securite {
    private final JwtService jwtService;
    private final AuthService authService;

    public Securite(JwtService jwtService, AuthService authService) {
        this.jwtService = jwtService;
        this.authService = authService;
    }

    /** Utilisateur connecté (n'importe quel rôle) ; 401 sinon. */
    public Utilisateur connecte(Context ctx) {
        String entete = ctx.header("Authorization");
        if (entete == null || !entete.startsWith("Bearer ")) {
            throw ErreurMetier.nonAuthentifie("NON_AUTHENTIFIE", "Connexion requise");
        }
        Integer id = jwtService.verifier(entete.substring(7).trim());
        Utilisateur u = id == null ? null : authService.trouverParId(id);
        if (u == null) {
            throw ErreurMetier.nonAuthentifie("JETON_INVALIDE", "Session expirée ou invalide, reconnectez-vous");
        }
        return u;
    }

    /** Utilisateur connecté qui possède l'un des rôles demandés ; 403 sinon. */
    public Utilisateur avecRole(Context ctx, String... roles) {
        Utilisateur u = connecte(ctx);
        if (!Arrays.asList(roles).contains(u.getRole())) {
            throw ErreurMetier.interdit("Rôle requis : " + String.join(" ou ", roles));
        }
        return u;
    }
}
