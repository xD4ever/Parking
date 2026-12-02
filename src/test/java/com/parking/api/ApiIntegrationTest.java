package com.parking.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.parking.config.Configuration;
import com.parking.dao.ConnexionBD;
import com.parking.service.BanqueSimulee;
import org.junit.jupiter.api.*;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests de bout en bout : vrai serveur HTTP + vraie base PostgreSQL de test.
 * Base utilisée : TEST_DB_URL (défaut jdbc:postgresql://localhost:5432/parking_test),
 * TEST_DB_USER (défaut postgres), TEST_DB_PASSWORD.
 * ATTENTION : la base de test est entièrement vidée au début.
 * Si la base n'est pas joignable, ces tests sont ignorés (et non en échec).
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ApiIntegrationTest {
    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final String ADMIN_EMAIL = "admin@test.fr";
    private static final String ADMIN_MDP = "AdminTest123!";

    private Application app;
    private final HttpClient http = HttpClient.newHttpClient();
    private String base;
    private String jetonAdmin;
    private final AtomicInteger compteur = new AtomicInteger();

    @BeforeAll
    void demarrer() throws Exception {
        String url = env("TEST_DB_URL", "jdbc:postgresql://localhost:5432/parking_test");
        String user = env("TEST_DB_USER", "postgres");
        String mdp = env("TEST_DB_PASSWORD", "");
        Assumptions.assumeTrue(baseJoignable(url, user, mdp), "Base de test PostgreSQL non joignable : tests d'intégration ignorés");

        Configuration config = Configuration.charger().avec(Map.of(
                "db.url", url, "db.user", user, "db.password", mdp,
                "app.port", "0", "banque.mode", "ACCEPTER", "demo.donnees", "false",
                "admin.email", ADMIN_EMAIL, "admin.motDePasse", ADMIN_MDP,
                "jwt.secret", "secret-de-test-suffisamment-long-pour-hmac-256"));

        // Repart d'une base vide
        ConnexionBD.initialiser(config);
        ConnexionBD.executerScript("reset.sql");

        app = Application.demarrer(config);
        base = "http://localhost:" + app.port() + Application.PREFIXE;
        jetonAdmin = connexion(ADMIN_EMAIL, ADMIN_MDP);
    }

    @AfterAll
    void arreter() {
        if (app != null) {
            app.arreter();
        }
    }

    // ======================= Authentification =======================

    @Test
    void inscriptionConnexionEtMessageNeutre() throws Exception {
        String email = "conducteur" + compteur.incrementAndGet() + "@test.fr";
        Reponse insc = appel("POST", "/auth/inscription", null, Map.of(
                "nom", "Zouch", "prenom", "Malek", "email", email, "telephone", "0612345678", "motDePasse", "motdepasse1"));
        assertEquals(201, insc.statut);
        assertNotNull(insc.json.get("token").asText());
        assertEquals("CONDUCTEUR", insc.json.at("/utilisateur/role").asText());
        assertFalse(insc.json.toString().contains("motDePasse"), "Le mot de passe ne doit jamais être renvoyé");

        // Email déjà pris
        assertEquals(409, appel("POST", "/auth/inscription", null, Map.of(
                "nom", "X", "prenom", "Y", "email", email, "motDePasse", "motdepasse1")).statut);

        // Mauvais mot de passe et email inconnu : même réponse neutre
        Reponse faux = appel("POST", "/auth/connexion", null, Map.of("email", email, "motDePasse", "mauvais!!"));
        Reponse inconnu = appel("POST", "/auth/connexion", null, Map.of("email", "personne@test.fr", "motDePasse", "mauvais!!"));
        assertEquals(401, faux.statut);
        assertEquals(401, inconnu.statut);
        assertEquals("Identifiants incorrects", faux.json.get("message").asText());
        assertEquals(faux.json.toString(), inconnu.json.toString());

        // /moi avec et sans jeton
        String jeton = connexion(email, "motdepasse1");
        assertEquals(email, appel("GET", "/moi", jeton, null).json.get("email").asText());
        assertEquals(401, appel("GET", "/moi", null, null).statut);
        assertEquals(401, appel("GET", "/moi", "jeton-bidon", null).statut);
    }

    @Test
    void inscriptionAdminInterditeEtControleDesRoles() throws Exception {
        assertEquals(400, appel("POST", "/auth/inscription", null, Map.of(
                "nom", "X", "prenom", "Y", "email", "pirate@test.fr", "motDePasse", "motdepasse1", "role", "ADMIN")).statut);

        String conducteur = nouveauCompte("CONDUCTEUR");
        Reponse r = appel("GET", "/admin/places?aValider=true", conducteur, null);
        assertEquals(403, r.statut);
        assertEquals("ACCES_INTERDIT", r.json.get("code").asText());
        assertEquals(200, appel("GET", "/admin/places?aValider=true", jetonAdmin, null).statut);
    }

    // ======================= Recherche =======================

    @Test
    void rechercheNeRenvoieQueLesPlacesCompatibles() throws Exception {
        double lat = 10.0;
        String loueur = nouveauCompte("LOUEUR");
        int standard = placeValidee(loueur, "STANDARD", 200, lat);
        int electrique = placeValidee(loueur, "ELECTRIQUE", 250, lat);
        int camion = placeValidee(loueur, "CAMION", 400, lat);

        assertEquals(Set.of(standard), idsTrouves("NORMALE", lat));
        assertEquals(Set.of(standard), idsTrouves("THERMIQUE", lat));
        assertEquals(Set.of(standard, electrique), idsTrouves("ELECTRIQUE", lat));
        assertEquals(Set.of(camion), idsTrouves("CAMION", lat));

        // Le prix renvoyé = tarif x durée (3 h)
        Reponse r = appel("GET", "/places/recherche?typeVehicule=CAMION&dureeHeures=3&rayonKm=1&lat=" + lat + "&lng=" + lat
                + "&debut=" + enc(demainA(10)), null, null);
        assertEquals(1200, r.json.at("/elements/0/prixTotalCentimes").asLong());
    }

    @Test
    void placeNonValideeInvisibleEtNonReservable() throws Exception {
        double lat = 11.0;
        String loueur = nouveauCompte("LOUEUR");
        Reponse place = appel("POST", "/loueur/places", loueur, nouvellePlace("STANDARD", 200, lat));
        int id = place.json.get("id").asInt();
        assertEquals("EN_VERIFICATION", place.json.get("statutValidation").asText());
        ajouterDisponibilite(loueur, id);
        assertTrue(idsTrouves("THERMIQUE", lat).isEmpty());

        String conducteur = nouveauCompte("CONDUCTEUR");
        String immat = vehicule(conducteur, "THERMIQUE");
        assertEquals(422, reserver(conducteur, id, immat, demainA(10), 2).statut);
    }

    // ======================= Réservation et paiement =======================

    @Test
    void reserverPuisPayerConfirmeEtCrediteLeLoueur() throws Exception {
        double lat = 12.0;
        String loueur = nouveauCompte("LOUEUR");
        int place = placeValidee(loueur, "STANDARD", 250, lat);
        String conducteur = nouveauCompte("CONDUCTEUR");
        String immat = vehicule(conducteur, "THERMIQUE");

        Reponse res = reserver(conducteur, place, immat, demainA(14), 3);
        assertEquals(201, res.statut, res.json.toString());
        assertEquals("EN_ATTENTE", res.json.get("statut").asText());
        assertEquals(750, res.json.get("prixTotalCentimes").asLong());
        assertFalse(res.json.get("expireLe").isNull());
        int idRes = res.json.get("id").asInt();

        // La place n'apparaît plus dans la recherche sur ce créneau (bloquée pendant le paiement)
        assertFalse(idsTrouves("THERMIQUE", lat, demainA(14), 3).contains(place));

        Reponse paiement = appel("POST", "/reservations/" + idRes + "/paiement", conducteur, Map.of("modePaiement", "CARTE_BANCAIRE"));
        assertEquals(200, paiement.statut, paiement.json.toString());
        assertEquals("CONFIRMEE", paiement.json.get("statut").asText());
        assertEquals(750, paiement.json.at("/paiement/montantCentimes").asLong());

        // Payer deux fois est refusé
        assertEquals(409, appel("POST", "/reservations/" + idRes + "/paiement", conducteur, Map.of("modePaiement", "CARTE_BANCAIRE")).statut);

        Reponse revenus = appel("GET", "/loueur/revenus", loueur, null);
        assertEquals(750, revenus.json.get("totalCentimes").asLong());
        assertEquals(1, revenus.json.get("reservationsAVenir").asInt());

        Reponse mes = appel("GET", "/moi/reservations?statut=CONFIRMEE", conducteur, null);
        assertEquals(1, mes.json.get("total").asInt());

        // Un autre conducteur ne voit pas cette réservation
        assertEquals(404, appel("GET", "/reservations/" + idRes, nouveauCompte("CONDUCTEUR"), null).statut);
    }

    @Test
    void paiementRefuseAnnuleEtLibereLaPlace() throws Exception {
        String loueur = nouveauCompte("LOUEUR");
        int place = placeValidee(loueur, "STANDARD", 200, 13.0);
        String conducteur = nouveauCompte("CONDUCTEUR");
        String immat = vehicule(conducteur, "THERMIQUE");
        int idRes = reserver(conducteur, place, immat, demainA(9), 2).json.get("id").asInt();

        app.banque().setMode(BanqueSimulee.Mode.REFUSER);
        try {
            Reponse r = appel("POST", "/reservations/" + idRes + "/paiement", conducteur, Map.of("modePaiement", "CARTE_BANCAIRE"));
            assertEquals(422, r.statut);
            assertEquals("PAIEMENT_REFUSE", r.json.get("code").asText());
            assertEquals("ANNULEE", r.json.at("/details/reservation/statut").asText());
        } finally {
            app.banque().setMode(BanqueSimulee.Mode.ACCEPTER);
        }
        // La place est de nouveau libre : on peut la réserver sur le même créneau
        assertEquals(201, reserver(conducteur, place, immat, demainA(9), 2).statut);
    }

    @Test
    void doubleReservationRenvoie409AvecEtatAJour() throws Exception {
        String loueur = nouveauCompte("LOUEUR");
        int place = placeValidee(loueur, "STANDARD", 200, 14.0);
        String c1 = nouveauCompte("CONDUCTEUR");
        String c2 = nouveauCompte("CONDUCTEUR");

        assertEquals(201, reserver(c1, place, vehicule(c1, "THERMIQUE"), demainA(10), 2).statut);
        Reponse conflit = reserver(c2, place, vehicule(c2, "THERMIQUE"), demainA(11), 2);
        assertEquals(409, conflit.statut);
        assertEquals("PLACE_DEJA_RESERVEE", conflit.json.get("code").asText());
        assertEquals(1, conflit.json.at("/details/creneauxOccupes").size());

        // Créneau collé juste après : autorisé
        assertEquals(201, reserver(c2, place, vehicule(c2, "THERMIQUE"), demainA(12), 1).statut);
    }

    @Test
    void unVehiculeNePeutPasEtreADeuxEndroits() throws Exception {
        String loueur = nouveauCompte("LOUEUR");
        int p1 = placeValidee(loueur, "STANDARD", 200, 15.0);
        int p2 = placeValidee(loueur, "STANDARD", 200, 15.0);
        String c = nouveauCompte("CONDUCTEUR");
        String immat = vehicule(c, "THERMIQUE");

        assertEquals(201, reserver(c, p1, immat, demainA(10), 2).statut);
        Reponse r = reserver(c, p2, immat, demainA(11), 2);
        assertEquals(409, r.statut);
        assertEquals("VEHICULE_DEJA_RESERVE", r.json.get("code").asText());
        // avec un deuxième véhicule c'est possible
        assertEquals(201, reserver(c, p2, vehicule(c, "THERMIQUE"), demainA(11), 2).statut);
    }

    @Test
    void vehiculeIncompatibleEtHorsDisponibilite() throws Exception {
        String loueur = nouveauCompte("LOUEUR");
        int electrique = placeValidee(loueur, "ELECTRIQUE", 300, 16.0);
        String c = nouveauCompte("CONDUCTEUR");

        Reponse r = reserver(c, electrique, vehicule(c, "THERMIQUE"), demainA(10), 2);
        assertEquals(422, r.statut);
        assertEquals("VEHICULE_INCOMPATIBLE", r.json.get("code").asText());

        // Les disponibilités ouvertes durent 30 jours : dans 60 jours la place est fermée
        String loin = OffsetDateTime.now(PARIS).plusDays(60).withHour(10).withMinute(0).withSecond(0).withNano(0).toString();
        Reponse hors = reserver(c, electrique, vehicule(c, "ELECTRIQUE"), loin, 2);
        assertEquals(422, hors.statut);
        assertEquals("HORS_DISPONIBILITE", hors.json.get("code").asText());
    }

    @Test
    void annulationRembourseLeLoueur() throws Exception {
        String loueur = nouveauCompte("LOUEUR");
        int place = placeValidee(loueur, "STANDARD", 300, 17.0);
        String c = nouveauCompte("CONDUCTEUR");
        int idRes = reserver(c, place, vehicule(c, "THERMIQUE"), demainA(8), 2).json.get("id").asInt();
        appel("POST", "/reservations/" + idRes + "/paiement", c, Map.of("modePaiement", "PAYPAL"));
        assertEquals(600, appel("GET", "/loueur/revenus", loueur, null).json.get("totalCentimes").asLong());

        Reponse annul = appel("POST", "/reservations/" + idRes + "/annulation", c, null);
        assertEquals(200, annul.statut);
        assertEquals("ANNULEE", annul.json.get("statut").asText());
        assertEquals(0, appel("GET", "/loueur/revenus", loueur, null).json.get("totalCentimes").asLong());
        assertEquals(409, appel("POST", "/reservations/" + idRes + "/annulation", c, null).statut);
    }

    @Test
    void adminVoitEtAnnuleLesReservations() throws Exception {
        String loueur = nouveauCompte("LOUEUR");
        int place = placeValidee(loueur, "STANDARD", 300, 18.0);
        String c = nouveauCompte("CONDUCTEUR");
        String email = appel("GET", "/moi", c, null).json.get("email").asText();
        int idRes = reserver(c, place, vehicule(c, "THERMIQUE"), demainA(9), 2).json.get("id").asInt();
        appel("POST", "/reservations/" + idRes + "/paiement", c, Map.of("modePaiement", "PAYPAL"));

        // Réservé aux administrateurs
        assertEquals(403, appel("GET", "/admin/reservations", c, null).statut);
        assertEquals(403, appel("POST", "/admin/reservations/" + idRes + "/annulation", c, null).statut);

        // Liste filtrée par statut, avec le conducteur
        Reponse liste = appel("GET", "/admin/reservations?statut=CONFIRMEE&taille=100", jetonAdmin, null);
        assertEquals(200, liste.statut);
        JsonNode trouvee = null;
        for (JsonNode r : liste.json.get("elements")) {
            assertEquals("CONFIRMEE", r.get("statut").asText());
            if (r.get("id").asInt() == idRes) {
                trouvee = r;
            }
        }
        assertNotNull(trouvee, "La réservation doit apparaître dans la liste de l'administrateur");
        assertEquals(email, trouvee.at("/conducteur/email").asText());
        assertEquals(400, appel("GET", "/admin/reservations?statut=INCONNU", jetonAdmin, null).statut);

        // Annulation par l'admin : remboursement du loueur, puis plus annulable
        Reponse annul = appel("POST", "/admin/reservations/" + idRes + "/annulation", jetonAdmin, null);
        assertEquals(200, annul.statut);
        assertEquals("ANNULEE", annul.json.get("statut").asText());
        assertEquals(0, appel("GET", "/loueur/revenus", loueur, null).json.get("totalCentimes").asLong());
        assertEquals(409, appel("POST", "/admin/reservations/" + idRes + "/annulation", jetonAdmin, null).statut);
        assertEquals(404, appel("POST", "/admin/reservations/999999/annulation", jetonAdmin, null).statut);
    }

    /** 10 conducteurs réservent la même place au même moment : un seul doit réussir. */
    @Test
    void concurrenceUnSeulGagnant() throws Exception {
        String loueur = nouveauCompte("LOUEUR");
        int place = placeValidee(loueur, "STANDARD", 200, 18.0);
        int n = 10;
        List<String[]> conducteurs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String jeton = nouveauCompte("CONDUCTEUR");
            conducteurs.add(new String[]{jeton, vehicule(jeton, "THERMIQUE")});
        }

        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch depart = new CountDownLatch(1);
        List<Future<Integer>> resultats = new ArrayList<>();
        for (String[] c : conducteurs) {
            resultats.add(pool.submit(() -> {
                depart.await();
                return reserver(c[0], place, c[1], demainA(15), 2).statut;
            }));
        }
        depart.countDown();
        List<Integer> statuts = new ArrayList<>();
        for (Future<Integer> f : resultats) {
            statuts.add(f.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertEquals(1, Collections.frequency(statuts, 201), "statuts : " + statuts);
        assertEquals(n - 1, Collections.frequency(statuts, 409), "statuts : " + statuts);
    }

    @Test
    void vehiculesEtErreursDeFormat() throws Exception {
        String c = nouveauCompte("CONDUCTEUR");
        String immat = vehicule(c, "ELECTRIQUE");
        assertEquals(1, appel("GET", "/moi/vehicules", c, null).json.size());
        vehicule(c, "NORMALE"); // type accepté par l'API et par la contrainte CHECK de la base
        assertEquals(2, appel("GET", "/moi/vehicules", c, null).json.size());
        assertEquals(409, appel("POST", "/moi/vehicules", c, Map.of(
                "immatriculation", immat, "marque", "R", "modele", "Z", "typeVehicule", "ELECTRIQUE")).statut);
        assertEquals(400, appel("POST", "/moi/vehicules", c, Map.of(
                "immatriculation", "ZZ-999-ZZ", "marque", "R", "modele", "Z", "typeVehicule", "AVION")).statut);
        assertEquals(204, appel("DELETE", "/moi/vehicules/" + immat, c, null).statut);
        assertEquals(400, appel("GET", "/places/recherche?debut=hier&dureeHeures=2", null, null).statut);
        Reponse inconnue = appel("GET", "/route/inexistante", null, null);
        assertEquals(404, inconnue.statut);
        assertEquals("ROUTE_INTROUVABLE", inconnue.json.get("code").asText());
    }

    // ======================= Outils de test =======================

    private record Reponse(int statut, JsonNode json) {
    }

    private Reponse appel(String methode, String chemin, String jeton, Object corps) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + chemin)).header("Content-Type", "application/json");
        if (jeton != null) {
            b.header("Authorization", "Bearer " + jeton);
        }
        String body = corps == null ? "" : OutilsHttp.JSON.writeValueAsString(corps);
        b.method(methode, corps == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        HttpResponse<String> r = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
        JsonNode json = r.body() == null || r.body().isBlank() ? null : OutilsHttp.JSON.readTree(r.body());
        return new Reponse(r.statusCode(), json);
    }

    private String connexion(String email, String mdp) throws Exception {
        Reponse r = appel("POST", "/auth/connexion", null, Map.of("email", email, "motDePasse", mdp));
        assertEquals(200, r.statut, "connexion " + email);
        return r.json.get("token").asText();
    }

    private String nouveauCompte(String role) throws Exception {
        String email = role.toLowerCase() + compteur.incrementAndGet() + "-" + UUID.randomUUID() + "@test.fr";
        Reponse r = appel("POST", "/auth/inscription", null, Map.of(
                "nom", "Test", "prenom", role, "email", email, "motDePasse", "motdepasse1", "role", role));
        assertEquals(201, r.statut, r.json.toString());
        return r.json.get("token").asText();
    }

    private String vehicule(String jeton, String type) throws Exception {
        String immat = "T" + compteur.incrementAndGet() + "-" + (100 + new Random().nextInt(899));
        Reponse r = appel("POST", "/moi/vehicules", jeton, Map.of(
                "immatriculation", immat, "marque", "Marque", "modele", "Modele", "typeVehicule", type));
        assertEquals(201, r.statut, r.json.toString());
        return r.json.get("immatriculation").asText();
    }

    private Map<String, Object> nouvellePlace(String type, long tarifCentimes, double lat) {
        return Map.of("numero", "P" + compteur.incrementAndGet(), "typePlace", type, "tarifHoraireCentimes", tarifCentimes,
                "nouveauParking", Map.of("nom", "Parking test", "adresse", "1 rue du Test", "latitude", lat, "longitude", lat));
    }

    /** Crée une place, la fait valider par l'admin et l'ouvre pendant 30 jours. */
    private int placeValidee(String jetonLoueur, String type, long tarifCentimes, double lat) throws Exception {
        Reponse place = appel("POST", "/loueur/places", jetonLoueur, nouvellePlace(type, tarifCentimes, lat));
        assertEquals(201, place.statut, place.json.toString());
        int id = place.json.get("id").asInt();
        Reponse v = appel("POST", "/admin/places/" + id + "/validation", jetonAdmin, Map.of("decision", "VALIDEE"));
        assertEquals("VALIDEE", v.json.get("statutValidation").asText());
        ajouterDisponibilite(jetonLoueur, id);
        return id;
    }

    private void ajouterDisponibilite(String jetonLoueur, int idPlace) throws Exception {
        OffsetDateTime debut = LocalDate.now(PARIS).atStartOfDay(PARIS).toOffsetDateTime();
        Reponse d = appel("POST", "/loueur/places/" + idPlace + "/disponibilites", jetonLoueur, Map.of(
                "debut", debut.toString(), "fin", debut.plusDays(30).toString(), "recurrente", false));
        assertEquals(201, d.statut, d.json.toString());
    }

    private Reponse reserver(String jeton, int place, String immat, String debut, int heures) throws Exception {
        return appel("POST", "/reservations", jeton, Map.of(
                "placeId", place, "immatriculation", immat, "debut", debut, "dureeHeures", heures));
    }

    private Set<Integer> idsTrouves(String typeVehicule, double lat) throws Exception {
        return idsTrouves(typeVehicule, lat, demainA(10), 2);
    }

    private Set<Integer> idsTrouves(String typeVehicule, double lat, String debut, int heures) throws Exception {
        Reponse r = appel("GET", "/places/recherche?typeVehicule=" + typeVehicule + "&lat=" + lat + "&lng=" + lat
                + "&rayonKm=1&dureeHeures=" + heures + "&debut=" + enc(debut), null, null);
        assertEquals(200, r.statut, r.json.toString());
        Set<Integer> ids = new HashSet<>();
        r.json.get("elements").forEach(e -> ids.add(e.at("/place/id").asInt()));
        return ids;
    }

    private static String demainA(int heure) {
        return LocalDate.now(PARIS).plusDays(1).atTime(LocalTime.of(heure, 0)).atZone(PARIS).toOffsetDateTime().toString();
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static String env(String nom, String defaut) {
        String v = System.getenv(nom);
        return v == null || v.isBlank() ? defaut : v;
    }

    private static boolean baseJoignable(String url, String user, String mdp) {
        try (Connection c = DriverManager.getConnection(url, user, mdp)) {
            return c.isValid(2);
        } catch (Exception e) {
            return false;
        }
    }
}
