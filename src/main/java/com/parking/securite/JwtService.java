package com.parking.securite;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.parking.modele.utilisateur.Utilisateur;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

/**
 * Création et vérification des jetons JWT (HMAC-SHA256).
 * Le jeton contient l'id de l'utilisateur (sub) et son rôle.
 * Responsable : Malek
 */
public class JwtService {
    private static final String EMETTEUR = "parking-api";

    private final Algorithm algorithme;
    private final JWTVerifier verificateur;
    private final int dureeHeures;

    public JwtService(String secret, int dureeHeures) {
        if (secret == null || secret.length() < 32) {
            throw new IllegalArgumentException("Le secret JWT doit contenir au moins 32 caractères");
        }
        this.algorithme = Algorithm.HMAC256(secret);
        this.verificateur = JWT.require(algorithme).withIssuer(EMETTEUR).build();
        this.dureeHeures = dureeHeures;
    }

    /** Secret aléatoire pour le développement (les jetons ne survivent pas à un redémarrage). */
    public static String secretAleatoire() {
        byte[] octets = new byte[48];
        new SecureRandom().nextBytes(octets);
        return Base64.getEncoder().encodeToString(octets);
    }

    public String creerJeton(Utilisateur u) {
        return JWT.create()
                .withIssuer(EMETTEUR)
                .withSubject(String.valueOf(u.getIdUtilisateur()))
                .withClaim("role", u.getRole())
                .withIssuedAt(Instant.now())
                .withExpiresAt(expiration())
                .sign(algorithme);
    }

    public Instant expiration() {
        return Instant.now().plus(dureeHeures, ChronoUnit.HOURS);
    }

    /** Renvoie l'id de l'utilisateur, ou null si le jeton est invalide ou expiré. */
    public Integer verifier(String jeton) {
        try {
            return Integer.valueOf(verificateur.verify(jeton).getSubject());
        } catch (JWTVerificationException | NumberFormatException e) {
            return null;
        }
    }
}
