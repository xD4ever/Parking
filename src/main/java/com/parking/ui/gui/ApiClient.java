package com.parking.ui.gui;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.util.Conversion;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Client HTTP de l'interface graphique : tous les échanges avec le backend passent par l'API REST
 * (aucun accès direct à la base depuis l'interface). Les routes sont décrites dans openapi.yaml.
 */
public class ApiClient {

    /** Erreur renvoyée par l'API : on affiche son message à l'utilisateur. */
    public static class ErreurApi extends RuntimeException {
        private final int statut;
        private final String code;

        public ErreurApi(int statut, String code, String message) {
            super(message);
            this.statut = statut;
            this.code = code;
        }

        public int getStatut() {
            return statut;
        }

        public String getCode() {
            return code;
        }
    }

    private static final ObjectMapper JSON = new ObjectMapper();

    private final String urlBase;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private String jeton;
    private Runnable surSessionExpiree = () -> { };

    public ApiClient(String urlBase) {
        this.urlBase = urlBase;
    }

    public String getUrlBase() {
        return urlBase;
    }

    /** Action lancée quand l'API refuse le jeton (expiré, ou API redémarrée avec un autre secret). */
    public void surSessionExpiree(Runnable action) {
        this.surSessionExpiree = action;
    }

    // ---------- Authentification ----------

    /** POST /auth/connexion : mémorise le jeton et renvoie l'utilisateur connecté. */
    public Utilisateur connexion(String email, String motDePasse) {
        JsonNode r = post("/auth/connexion", Map.of("email", email, "motDePasse", motDePasse));
        return memoriserSession(r);
    }

    /** POST /auth/inscription : crée le compte et connecte directement l'utilisateur. */
    public Utilisateur inscription(String prenom, String nom, String email, String telephone, String motDePasse) {
        Map<String, Object> corps = new LinkedHashMap<>();
        corps.put("prenom", prenom);
        corps.put("nom", nom);
        corps.put("email", email);
        corps.put("telephone", telephone);
        corps.put("motDePasse", motDePasse);
        return memoriserSession(post("/auth/inscription", corps));
    }

    /** GET /moi : relit le compte (le rôle change quand un conducteur publie sa première place). */
    public Utilisateur moi() {
        return versUtilisateur(get("/moi"));
    }

    public void deconnexion() {
        jeton = null;
    }

    public boolean estConnecte() {
        return jeton != null;
    }

    // ---------- Appels génériques ----------

    public JsonNode get(String chemin) {
        return envoyer("GET", chemin, null);
    }

    public JsonNode post(String chemin, Object corps) {
        return envoyer("POST", chemin, corps);
    }

    public JsonNode put(String chemin, Object corps) {
        return envoyer("PUT", chemin, corps);
    }

    public JsonNode delete(String chemin) {
        return envoyer("DELETE", chemin, null);
    }

    private JsonNode envoyer(String methode, String chemin, Object corps) {
        try {
            HttpRequest.Builder requete = HttpRequest.newBuilder(URI.create(urlBase + chemin))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json");
            if (jeton != null) {
                requete.header("Authorization", "Bearer " + jeton);
            }
            requete.method(methode, corps == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(corps)));

            HttpResponse<String> reponse = http.send(requete.build(), HttpResponse.BodyHandlers.ofString());
            JsonNode json = reponse.body() == null || reponse.body().isBlank() ? null : JSON.readTree(reponse.body());
            if (reponse.statusCode() >= 400) {
                String code = json != null && json.has("code") ? json.get("code").asText() : "ERREUR";
                String message = json != null && json.has("message") ? json.get("message").asText() : "Erreur " + reponse.statusCode();
                if (reponse.statusCode() == 401 && jeton != null && !"IDENTIFIANTS_INCORRECTS".equals(code)) {
                    jeton = null;
                    surSessionExpiree.run();
                }
                throw new ErreurApi(reponse.statusCode(), code, message);
            }
            return json;
        } catch (IOException e) {
            throw new ErreurApi(0, "SERVEUR_INJOIGNABLE", "Le serveur Garéo ne répond pas. Vérifie ta connexion Internet et réessaie.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ErreurApi(0, "INTERROMPU", "Requête interrompue");
        }
    }

    /** Lit la réponse { token, utilisateur } et garde le jeton pour les appels suivants. */
    private Utilisateur memoriserSession(JsonNode r) {
        jeton = r.get("token").asText();
        return versUtilisateur(r.get("utilisateur"));
    }

    private static Utilisateur versUtilisateur(JsonNode u) {
        return new Utilisateur(
                u.get("id").asInt(),
                u.get("nom").asText(),
                u.get("prenom").asText(),
                u.get("email").asText(),
                null, // le mot de passe ne quitte jamais le serveur
                u.path("telephone").isNull() ? null : u.path("telephone").asText(null),
                date(u.path("dateInscription")),
                u.get("role").asText());
    }

    // ---------- Conversions ----------

    /** Encode une valeur de paramètre d'URL (une date contient un « + »). */
    public static String enc(String valeur) {
        return URLEncoder.encode(valeur, StandardCharsets.UTF_8);
    }

    /** Date de l'interface (fuseau de l'application) -> ISO 8601 avec décalage, comme l'attend l'API. */
    public static String iso(LocalDateTime date) {
        return DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(Conversion.versOffset(date.truncatedTo(ChronoUnit.SECONDS)));
    }

    /** Date ISO 8601 renvoyée par l'API -> date locale (null si absente). */
    public static LocalDateTime date(JsonNode valeur) {
        if (valeur == null || valeur.isNull() || valeur.isMissingNode() || valeur.asText().isBlank()) {
            return null;
        }
        return Conversion.versLocal(OffsetDateTime.parse(valeur.asText()));
    }
}
