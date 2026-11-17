# Parking — backend REST (projet TP Java)

API REST Java 17 + Javalin + JDBC pur (PostgreSQL). Contrat partagé avec le front : [`src/main/resources/openapi.yaml`](src/main/resources/openapi.yaml)
(aussi servi par l'API sur `GET /api/v1/openapi.yaml`).

## Lancer l'application (API + interface Gareo)

1. Démarrer la base PostgreSQL. Au choix :
   - **Docker** (base `parking_db`, utilisateur `parking_user`) : `docker compose -f src/docker-compose.yml up -d`
   - **PostgreSQL installé sur le PC** : créer la base puis définir `DB_URL` / `DB_USER` :
     ```bash
     psql -U postgres -c "CREATE DATABASE parking_db"
     ```
2. Définir les variables d'environnement (IntelliJ : Run → Edit Configurations → Environment variables) :
   ```
   DB_PASSWORD=parking_password;JWT_SECRET=une-longue-chaine-aleatoire-de-32-caracteres-minimum;ADMIN_EMAIL=admin@parking.fr;ADMIN_MOT_DE_PASSE=Admin12345!
   ```
   (avec un PostgreSQL local, ajouter `DB_USER=postgres` et mettre son mot de passe dans `DB_PASSWORD`)
3. Lancer `com.parking.Main` dans IntelliJ (ou `mvn exec:java`) : l'API démarre sur
   http://localhost:7070/api/v1 puis la fenêtre Gareo s'ouvre. Les tables sont créées automatiquement (`schema.sql`).

Options de `Main` : `--api` (serveur seul), `--gui` (interface seule, l'API doit déjà tourner ; adresse via `API_URL`).

L'interface **ne touche jamais la base** : elle appelle l'API REST via `ui/gui/ApiClient` (HTTP + JWT).
Aujourd'hui la connexion et l'inscription sont branchées sur l'API ; les autres écrans affichent encore des données de maquette
et se brancheront avec `GareoContext.getInstance().getApi().get("/places/recherche?...")`, etc. (routes dans `openapi.yaml`).

## Lancer les tests

```powershell
psql -U postgres -c "CREATE DATABASE parking_test"
$env:TEST_DB_PASSWORD = "mot_de_passe_postgres"   # avec Docker : TEST_DB_USER=parking_user, TEST_DB_PASSWORD=parking_password
mvn test
```

- Tests unitaires (sans base) : hachage bcrypt, JWT, compatibilité véhicule/place, créneaux récurrents, prix.
- `ApiIntegrationTest` : démarre le vrai serveur sur la base **`parking_test` (vidée à chaque lancement)** et teste
  inscription/connexion, rôles, recherche, réservation + paiement, paiement refusé, double réservation (409),
  10 réservations simultanées (une seule gagne), annulation et remboursement.
  Si la base n'est pas joignable, ces tests sont **ignorés** (« Tests run: 0 ») et non en échec : vérifier qu'il y a bien 11 tests exécutés.

## Architecture

```
interface Gareo (ui/gui, Swing) ──HTTP/JSON + JWT──> api/controleur ──> service ──> dao (JDBC + PreparedStatement) ──> PostgreSQL
```

| Package | Rôle | Responsable |
|---|---|---|
| `modele/utilisateur` | Utilisateur, Loueur, Administrateur, Vehicule (`estCompatible`), TypeVehicule, Role | Malek |
| `modele/parking` | Parking, PlaceParking, Disponibilite (créneaux récurrents), TypePlace, StatutValidation | Mohamed |
| `modele/reservation` | Reservation, StatutReservation, Paiement, ModePaiement | Mohamed |
| `securite` | Hacheur (jBCrypt, coût 12), JwtService | Malek |
| `dao` | ConnexionBD (HikariCP, transactions SERIALIZABLE), un DAO par table | Youssef |
| `service` | AuthService, CompteService, RechercheService, ReservationService, LoueurService, AdminService, BanqueSimulee | équipe |
| `api` | Application (démarrage, routes, erreurs), Securite (JWT + rôles), contrôleurs, DTO | équipe |
| `ui/gui` | Interface Swing Gareo (écrans, thème) + `ApiClient` qui appelle l'API REST | équipe |

## Points clés du cahier des charges

- **Mots de passe** : `BCrypt.hashpw(mdp, BCrypt.gensalt(12))`, vérification `BCrypt.checkpw`, message neutre « Identifiants incorrects ».
- **Anti-double-réservation** (`ReservationService.creer`) : une transaction `SERIALIZABLE`, verrou `SELECT … FOR UPDATE`
  sur la place puis sur les réservations qui chevauchent ; conflit → rollback + **409** avec les créneaux occupés à jour.
  En dernier rempart, deux contraintes d'exclusion GiST (`tstzrange`) en base : une place / un véhicule ne peut pas avoir deux réservations actives qui se chevauchent.
- **Cycle de vie** : EN_ATTENTE (place bloquée 15 min) → paiement accepté : CONFIRMEE / refusé : ANNULEE (place libérée) → TERMINEE après la fin du créneau.
- **Banque simulée** : `banque.mode=ACCEPTER|REFUSER|ALEATOIRE` dans `config.properties` (ou `BANQUE_MODE`).
- **Places** : une place publiée est EN_VERIFICATION ; elle n'apparaît dans la recherche qu'après validation par un administrateur.

## Conventions JSON (voir openapi.yaml)

camelCase, dates ISO 8601 avec fuseau (`2026-11-05T14:00:00+01:00`), montants en **centimes**, énumérations en MAJUSCULES,
erreurs `{ "code", "message", "details" }`, pagination `page` (≥ 1) / `taille` (≤ 100).
