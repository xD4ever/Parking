# Parking — backend REST (projet TP Java)

API REST Java 17 + Javalin + JDBC pur (PostgreSQL). Contrat partagé avec le front : [`src/main/resources/openapi.yaml`](src/main/resources/openapi.yaml)
(aussi servi par l'API sur `GET /api/v1/openapi.yaml`).

## Lancer l'application (API + interface Gareo)

1. Démarrer la base PostgreSQL. Au choix :
   - **PostgreSQL installé sur le PC** (port 5432) : créer la base avec le compte `postgres`.
     Sous Windows, `psql` n'est pas dans le PATH : l'appeler par son chemin complet (PowerShell) :
     ```powershell
     & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -c "CREATE DATABASE parking_db"
     ```
     Ou, dans IntelliJ : fenêtre **Database** → connexion `postgres@localhost` → console → `CREATE DATABASE parking_db;`
   - **Docker** (base `parking_db`, utilisateur `parking_user`) : `docker compose -f src/docker-compose.yml up -d`.
     Le conteneur publie le port 5432 : si un PostgreSQL local tourne déjà sur ce port, arrêter l'un des deux.
2. Définir les variables d'environnement (IntelliJ : Run → Edit Configurations → `Main` → Environment variables) :
   - avec le PostgreSQL local :
     ```
     DB_USER=postgres;DB_PASSWORD=<mot de passe postgres>;JWT_SECRET=une-longue-chaine-aleatoire-de-32-caracteres-minimum;ADMIN_EMAIL=admin@parking.fr;ADMIN_MOT_DE_PASSE=Admin12345!
     ```
   - avec Docker : la même ligne avec `DB_USER=parking_user;DB_PASSWORD=parking_password`.

   Sans `ADMIN_EMAIL` / `ADMIN_MOT_DE_PASSE`, aucun administrateur n'est créé et les nouvelles places ne peuvent pas être validées.
3. Lancer `com.parking.Main` dans IntelliJ (ou `mvn exec:java`) : l'API démarre sur
   http://localhost:7070/api/v1 puis la fenêtre Gareo s'ouvre. Les tables sont créées automatiquement (`schema.sql`).
   Si la base est injoignable, une fenêtre « API indisponible » affiche la cause (mot de passe, base absente...).

Au premier démarrage sur une base vide, **5 places de démonstration** (celles des maquettes, à Valenciennes) sont créées
et déjà validées : la recherche « Gare de Valenciennes » fonctionne tout de suite. Désactivable avec `DEMO_DONNEES=false`.

Options de `Main` : `--api` (serveur seul), `--gui` (interface seule, l'API doit déjà tourner ; adresse via `API_URL`).

Variables d'environnement : chaque clé de `config.properties` en majuscules, `.` → `_`, et `_` entre les mots
d'une clé en camelCase (`db.url` → `DB_URL`, `admin.motDePasse` → `ADMIN_MOT_DE_PASSE`).

## Interface Gareo

L'interface **ne touche jamais la base** : elle appelle l'API REST via `ui/gui/ApiClient` (HTTP + JWT).

| Écran | Appels à l'API |
|---|---|
| Connexion / inscription | `POST /auth/connexion`, `POST /auth/inscription` |
| Profil et véhicules | `GET/POST /moi/vehicules`, `DELETE /moi/vehicules/{immat}` |
| Résultats de recherche | `GET /places/recherche` (filtre `zone` = destination ; sinon toutes les places compatibles) |
| Détail et paiement | `GET /places/{id}`, `POST /reservations`, `POST /reservations/{id}/paiement` |
| Mes réservations | `GET /moi/reservations`, paiement, `POST /reservations/{id}/annulation`, reçu |
| Louer ma place (4 étapes) | `GET /loueur/parkings`, `POST /loueur/places`, `POST /loueur/places/{id}/disponibilites` |
| Espace loueur | `GET /loueur/revenus`, `GET /loueur/places`, `PUT /loueur/places/{id}` (activer / désactiver) |
| Administration | `GET /admin/statistiques`, `GET /admin/places`, `POST .../validation`, `GET/DELETE /admin/utilisateurs` |

Restent des maquettes (hors périmètre du TP côté serveur) : suivi en direct, espace pro, soir de match, vision future,
ainsi que les informations d'accès (étape 2) et les documents (étape 4) de « Louer ma place », que l'API ne stocke pas.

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
  Si la base n'est pas joignable, ces tests sont **ignorés** (« Tests run: 0 ») et non en échec : vérifier que
  `ApiIntegrationTest` exécute bien 12 tests (33 tests au total).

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
