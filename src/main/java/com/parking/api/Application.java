package com.parking.api;

import com.parking.api.controleur.*;
import com.parking.api.dto.ReponsesDto.Erreur;
import com.parking.config.Configuration;
import com.parking.dao.ConnexionBD;
import com.parking.dao.DAOException;
import com.parking.securite.JwtService;
import com.parking.service.*;
import com.parking.util.Conversion;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpResponseException;
import io.javalin.json.JavalinJackson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.time.Duration;
import java.util.Map;

/**
 * Démarre l'API REST : configuration -> base de données -> services -> routes.
 * Toutes les routes sont préfixées par /api/v1.
 */
public class Application {
    public static final String PREFIXE = "/api/v1";
    private static final Logger LOG = LoggerFactory.getLogger(Application.class);

    private final Javalin serveur;
    private final BanqueSimulee banque;

    private Application(Javalin serveur, BanqueSimulee banque) {
        this.serveur = serveur;
        this.banque = banque;
    }

    /** Crée et démarre l'API. Le port 0 choisit un port libre (utile pour les tests). */
    public static Application demarrer(Configuration config) {
        // 1. Base de données
        Conversion.setFuseau(config.fuseau());
        ConnexionBD.initialiser(config);
        if (config.getBoolean("db.initialiser", true)) {
            ConnexionBD.executerScript("schema.sql");
        }
        if (config.getBoolean("demo.donnees", false)) {
            if (DonneesDemo.creerSiVide()) {
                LOG.info("Base vide : parkings de démonstration créés (désactivable avec DEMO_DONNEES=false)");
            } else {
                int ajoutees = DonneesDemo.completer();
                if (ajoutees > 0) {
                    LOG.info("{} places de démonstration ajoutées aux parkings existants", ajoutees);
                }
            }
        }

        // 2. Sécurité
        String secret = config.get("jwt.secret");
        if (secret == null) {
            LOG.warn("JWT_SECRET absent : secret aléatoire utilisé (les jetons seront invalidés au redémarrage)");
            secret = JwtService.secretAleatoire();
        }
        JwtService jwtService = new JwtService(secret, config.getInt("jwt.dureeHeures", 24));

        // 3. Services
        int minutesAttente = config.getInt("reservation.attente.minutes", 15);
        BanqueSimulee banque = new BanqueSimulee(BanqueSimulee.Mode.valueOf(config.get("banque.mode", "ACCEPTER").toUpperCase()));
        AuthService authService = new AuthService();
        authService.creerAdminSiAbsent(config.get("admin.email"), config.get("admin.motDePasse"));
        RechercheService rechercheService = new RechercheService(minutesAttente);
        long supplementChoixPlace = Conversion.versCentimes(Double.parseDouble(config.get("reservation.supplementChoixPlace", "1.00")));
        ReservationService reservationService = new ReservationService(banque, minutesAttente,
                config.getInt("reservation.dureeMaxHeures", 720), supplementChoixPlace);
        Securite securite = new Securite(jwtService, authService);

        // 4. Serveur HTTP
        Javalin app = Javalin.create(c -> {
            c.showJavalinBanner = false;
            c.jsonMapper(new JavalinJackson(OutilsHttp.JSON, false));
            c.bundledPlugins.enableCors(cors -> cors.addRule(regle -> {
                for (String origine : config.getListe("cors.origines")) {
                    regle.allowHost(origine);
                }
            }));
        });

        // 5. Routes
        app.get(PREFIXE + "/sante", ctx -> ctx.json(Map.of("statut", "OK")));
        app.get(PREFIXE + "/openapi.yaml", Application::contrat);
        Duration quartDHeure = Duration.ofMinutes(15);
        new AuthControleur(authService, new CompteService(), jwtService, securite,
                new LimiteurTentatives(config.getInt("securite.connexion.maxParEmail", 5), quartDHeure),
                new LimiteurTentatives(config.getInt("securite.connexion.maxParIp", 30), quartDHeure),
                new LimiteurTentatives(config.getInt("securite.inscription.maxParIp", 10), Duration.ofHours(1)),
                config.getBoolean("proxy.confiance", false)).enregistrer(app, PREFIXE);
        new PlaceControleur(rechercheService, supplementChoixPlace).enregistrer(app, PREFIXE);
        new ReservationControleur(reservationService, securite, config.getBoolean("demo.reservationSansPaiement", false))
                .enregistrer(app, PREFIXE);
        new LoueurControleur(new LoueurService(), securite).enregistrer(app, PREFIXE);
        new AdminControleur(new AdminService(), reservationService, securite).enregistrer(app, PREFIXE);

        // 6. Format d'erreur unique { code, message, details }
        app.exception(ErreurMetier.class, (e, ctx) ->
                erreur(ctx, e.getStatutHttp(), e.getCode(), e.getMessage(), e.getDetails()));
        app.exception(DAOException.class, (e, ctx) -> {
            if ("23505".equals(e.getSqlState())) { // contrainte d'unicité
                erreur(ctx, 409, "DOUBLON", "Cette ressource existe déjà", null);
            } else {
                LOG.error("Erreur base de données", e);
                erreur(ctx, 500, "ERREUR_INTERNE", "Erreur interne du serveur", null);
            }
        });
        app.exception(HttpResponseException.class, (e, ctx) -> {
            // Javalin signale une route inconnue par une NotFoundResponse (avant le gestionnaire app.error(404))
            if (e.getStatus() == 404) {
                erreur(ctx, 404, "ROUTE_INTROUVABLE", "Route inconnue : " + ctx.method() + " " + ctx.path(), null);
            } else {
                erreur(ctx, e.getStatus(), "ERREUR_HTTP", e.getMessage(), null);
            }
        });
        app.exception(Exception.class, (e, ctx) -> {
            LOG.error("Erreur inattendue", e);
            erreur(ctx, 500, "ERREUR_INTERNE", "Erreur interne du serveur", null);
        });
        app.error(404, ctx -> {
            if (ctx.attribute("erreurEcrite") == null) {
                erreur(ctx, 404, "ROUTE_INTROUVABLE", "Route inconnue : " + ctx.method() + " " + ctx.path(), null);
            }
        });

        app.start(config.getInt("app.port", 7070));
        LOG.info("API démarrée sur http://localhost:{}{}", app.port(), PREFIXE);
        return new Application(app, banque);
    }

    private static void erreur(Context ctx, int statut, String code, String message, Map<String, Object> details) {
        ctx.attribute("erreurEcrite", true);
        ctx.status(statut).json(new Erreur(code, message, details == null ? Map.of() : details));
    }

    /** Sert le contrat OpenAPI partagé avec le front. */
    private static void contrat(Context ctx) throws Exception {
        try (InputStream in = Application.class.getClassLoader().getResourceAsStream("openapi.yaml")) {
            if (in == null) {
                throw ErreurMetier.introuvable("CONTRAT_INTROUVABLE", "openapi.yaml introuvable");
            }
            ctx.contentType("application/yaml").result(in.readAllBytes());
        }
    }

    public int port() {
        return serveur.port();
    }

    public BanqueSimulee banque() {
        return banque;
    }

    public void arreter() {
        serveur.stop();
        ConnexionBD.fermerPool();
    }
}
