# Garéo — location de places de parking entre particuliers

Projet TP Java (FISA 3A). Une application de bureau **Garéo** (Swing) qui s'appuie sur une **API REST**
(Java 17, Javalin, JDBC, PostgreSQL) : les conducteurs cherchent et réservent une place près de leur destination,
les particuliers louent leur place, et un administrateur valide les places et modère la plateforme.

Le contrat de l'API est dans [`src/main/resources/openapi.yaml`](src/main/resources/openapi.yaml)
(l'API le sert aussi sur `GET /api/v1/openapi.yaml`).

---

## Sommaire

1. [Fonctionnalités](#fonctionnalités)
2. [Prérequis](#prérequis)
3. [Lancer l'application](#lancer-lapplication)
4. [Comptes](#comptes)
5. [Configuration](#configuration)
6. [Lancer les tests](#lancer-les-tests)
7. [Architecture](#architecture)
8. [API REST](#api-rest)
9. [Points clés du cahier des charges](#points-clés-du-cahier-des-charges)
10. [Limites connues](#limites-connues)

---

## Fonctionnalités

### Invité (sans compte)
- Chercher une place par destination, date, heure, durée et type de véhicule.
- Comparer les prix et voir le détail d'une place (horaires, créneaux déjà pris, compatibilité avec son véhicule).
- Pour réserver, voir ses réservations, son profil, l'espace loueur, **ajouter une place** ou l'administration,
  l'invité voit une page « Se connecter / Créer un compte » ; après la connexion, il revient sur l'écran demandé.

### Conducteur
- Inscription et connexion (mot de passe haché avec bcrypt, session par jeton JWT).
- Gestion de ses véhicules (thermique, électrique, camion) : seules les places compatibles sont proposées.
- Réservation d'un créneau, paiement (banque simulée), annulation avec remboursement tant que le créneau n'a pas commencé.
- « Mes réservations » : réservation en cours ou à venir, historique filtrable, reçus.

### Loueur
- « Louer ma place » en 4 étapes : parking et place, accès, créneaux d'ouverture, envoi pour vérification.
- Espace loueur : revenus (total et du mois), places publiées, activation / désactivation d'une place.
- Une nouvelle place reste **en vérification** et n'apparaît dans la recherche qu'après validation par un administrateur.

### Administrateur
L'en-tête d'administration a trois onglets :

| Onglet | Ce que l'administrateur peut faire |
|---|---|
| **Places à vérifier** | Voir les compteurs (places en attente, places validées, utilisateurs) et **valider ou refuser** les places soumises. |
| **Utilisateurs** | Voir tous les comptes et **supprimer** un utilisateur avec toutes ses données (véhicules, places, réservations). Un administrateur ne peut pas supprimer son propre compte. |
| **Réservations** | Voir **toutes les réservations** de la plateforme avec le conducteur (email au survol), filtrer par statut, et **annuler** une réservation pas encore commencée (le loueur est débité si elle était payée). |

L'administrateur a aussi accès à l'espace loueur.

---

## Prérequis

- **JDK 17 ou plus récent** (le projet compile en `--release 17`).
- **Maven 3** (celui fourni avec IntelliJ convient).
- **PostgreSQL 14 ou plus récent**, installé sur le PC ou lancé avec Docker.

---

## Lancer l'application

### 1. Créer la base PostgreSQL

Au choix :

- **PostgreSQL installé sur le PC** (port 5432), avec le compte `postgres`.
  Sous Windows, `psql` n'est pas dans le PATH : l'appeler par son chemin complet (PowerShell) :
  ```powershell
  & "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -c "CREATE DATABASE parking_db"
  ```
  Ou dans IntelliJ : fenêtre **Database** → connexion `postgres@localhost` → console → `CREATE DATABASE parking_db;`

- **Docker** (base `parking_db`, utilisateur `parking_user`, mot de passe `parking_password`) :
  ```powershell
  docker compose -f src/docker-compose.yml up -d postgres
  ```
  Le conteneur publie le port 5432 : si un PostgreSQL local tourne déjà sur ce port, arrêter l'un des deux.

Les tables sont créées automatiquement au démarrage de l'API (`schema.sql`, script idempotent).

### 2. Définir les variables d'environnement

Dans IntelliJ : **Run → Edit Configurations → `Main` → Environment variables**.

- Avec le PostgreSQL local :
  ```
  DB_USER=postgres;DB_PASSWORD=<mot de passe postgres>;JWT_SECRET=une-longue-chaine-aleatoire-de-32-caracteres-minimum;ADMIN_EMAIL=admin@parking.fr;ADMIN_MOT_DE_PASSE=Admin12345!
  ```
- Avec Docker : la même ligne avec `DB_USER=parking_user;DB_PASSWORD=parking_password`.

Sans `ADMIN_EMAIL` / `ADMIN_MOT_DE_PASSE`, aucun administrateur n'est créé et les nouvelles places ne peuvent pas être validées.

### 3. Démarrer

Lancer `com.parking.Main` dans IntelliJ, ou en ligne de commande :

```powershell
mvn exec:java                          # API + interface
mvn package; java -jar target/Parking-1.0-SNAPSHOT.jar   # jar exécutable
```

L'API démarre sur http://localhost:7070/api/v1, puis la fenêtre Garéo s'ouvre.
Si la base est injoignable, une fenêtre « API indisponible » affiche la cause (mot de passe, base absente...).

| Option de `Main` | Effet |
|---|---|
| *(aucune)* | API + interface dans le même processus |
| `--api` | API REST seule |
| `--gui` | Interface seule ; l'API doit déjà tourner (adresse via `API_URL`) |

### Avec Docker (base + API en conteneurs)

Le [`Dockerfile`](Dockerfile) construit l'API (compilation Maven, puis image JRE 17 qui lance `--api`) ;
[`src/docker-compose.yml`](src/docker-compose.yml) démarre PostgreSQL et l'API ensemble.
L'interface Swing, elle, se lance sur le PC.

```powershell
Copy-Item src/.env.example src/.env       # puis remplir JWT_SECRET, ADMIN_EMAIL, ADMIN_MOT_DE_PASSE
docker compose -f src/docker-compose.yml up -d --build
mvn exec:java "-Dexec.args=--gui"         # ou Main avec l'argument --gui dans IntelliJ
```

- L'API répond sur http://localhost:7070/api/v1 (contrôle de santé : `GET /api/v1/sante`).
- `src/.env` est ignoré par git ; sans `ADMIN_EMAIL` / `ADMIN_MOT_DE_PASSE`, aucun administrateur n'est créé.
- Si un PostgreSQL local occupe déjà le port 5432, mettre `POSTGRES_PORT=5433` dans `src/.env`
  (l'API du conteneur joint la base par le réseau interne, elle n'utilise pas ce port).
- Logs : `docker compose -f src/docker-compose.yml logs -f api` ; arrêt : `... down` (ajouter `-v` pour effacer la base).

### Données de démonstration

Au premier démarrage sur une base vide, **5 places de démonstration** (celles des maquettes, à Valenciennes) sont créées
et déjà validées : la recherche « Gare de Valenciennes » fonctionne tout de suite. Désactivable avec `DEMO_DONNEES=false`.

---

## Comptes

| Compte | Comment l'obtenir |
|---|---|
| **Administrateur** | Créé au démarrage à partir de `ADMIN_EMAIL` / `ADMIN_MOT_DE_PASSE` s'il n'existe pas encore (ex. `admin@parking.fr` / `Admin12345!`). Il n'est pas possible de créer un administrateur depuis l'inscription. |
| **Conducteur / loueur** | Bouton « Créer un compte » dans l'application. |
| `loueur.demo@gareo.fr` | Propriétaire des places de démonstration. Son mot de passe est **aléatoire et non conservé** : personne ne peut se connecter avec ce compte. |

---

## Configuration

Les valeurs par défaut sont dans [`src/main/resources/config.properties`](src/main/resources/config.properties).
**Aucun secret n'y est écrit** : chaque clé peut être surchargée par une variable d'environnement
(en MAJUSCULES, `.` → `_`, et `_` entre les mots d'une clé en camelCase : `db.url` → `DB_URL`, `admin.motDePasse` → `ADMIN_MOT_DE_PASSE`).

| Clé | Variable | Défaut | Rôle |
|---|---|---|---|
| `app.port` | `APP_PORT` | `7070` | Port HTTP de l'API |
| `app.fuseau` | `APP_FUSEAU` | `Europe/Paris` | Fuseau des dates renvoyées |
| `cors.origines` | `CORS_ORIGINES` | `http://localhost:5173`, `:3000`, `:4200` | Origines autorisées pour un front web (séparées par des virgules) |
| `db.url` | `DB_URL` | `jdbc:postgresql://localhost:5432/parking_db` | Base PostgreSQL |
| `db.user` / `db.password` | `DB_USER` / `DB_PASSWORD` | `parking_user` / *(vide)* | Identifiants de la base |
| `db.pool.taille` | `DB_POOL_TAILLE` | `10` | Connexions HikariCP |
| `db.initialiser` | `DB_INITIALISER` | `true` | Exécute `schema.sql` au démarrage |
| `jwt.secret` | `JWT_SECRET` | *(aléatoire)* | Secret de signature (32 caractères min.). Sans lui, les sessions sont perdues à chaque redémarrage. |
| `jwt.dureeHeures` | `JWT_DUREE_HEURES` | `24` | Durée de validité d'une session |
| `admin.email` / `admin.motDePasse` | `ADMIN_EMAIL` / `ADMIN_MOT_DE_PASSE` | *(vide)* | Compte administrateur créé au démarrage |
| `reservation.attente.minutes` | `RESERVATION_ATTENTE_MINUTES` | `15` | Temps pour payer avant que la place soit libérée |
| `reservation.dureeMaxHeures` | `RESERVATION_DUREE_MAX_HEURES` | `720` | Durée maximale d'une réservation |
| `banque.mode` | `BANQUE_MODE` | `ACCEPTER` | Banque simulée : `ACCEPTER`, `REFUSER` ou `ALEATOIRE` |
| `demo.donnees` | `DEMO_DONNEES` | `true` | Places de démonstration sur base vide |
| `api.url` | `API_URL` | `http://localhost:<app.port>/api/v1` | Adresse appelée par l'interface |

---

## Lancer les tests

```powershell
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -c "CREATE DATABASE parking_test"
$env:TEST_DB_PASSWORD = "mot_de_passe_postgres"   # avec Docker : TEST_DB_USER=parking_user, TEST_DB_PASSWORD=parking_password
mvn test
```

- **Tests unitaires** (sans base) : hachage bcrypt, JWT, configuration, compatibilité véhicule / place,
  créneaux récurrents, calcul des prix.
- **`ApiIntegrationTest`** : démarre le vrai serveur sur la base **`parking_test`, vidée à chaque lancement**, et teste
  inscription / connexion, contrôle des rôles, recherche, réservation et paiement, paiement refusé,
  double réservation (409), 10 réservations simultanées (une seule gagne), annulation et remboursement,
  et la liste / l'annulation des réservations par l'administrateur.

Si la base de test n'est pas joignable, les tests d'intégration sont **ignorés** (et non en échec).
Vérifier que `ApiIntegrationTest` exécute bien **13 tests** (**34 tests** au total).

---

## Architecture

```
Interface Garéo (ui/gui, Swing)
        │  HTTP / JSON + jeton JWT (ApiClient)
        ▼
api/controleur  ──>  service  ──>  dao (JDBC + PreparedStatement)  ──>  PostgreSQL
```

L'interface **ne touche jamais la base** : elle passe toujours par l'API REST.

| Package | Rôle | Responsable |
|---|---|---|
| `modele/utilisateur` | Utilisateur, Loueur, Administrateur, Vehicule (`estCompatible`), TypeVehicule, Role | Malek |
| `modele/parking` | Parking, PlaceParking, Disponibilite (créneaux récurrents), TypePlace, StatutValidation | Mohamed |
| `modele/reservation` | Reservation, StatutReservation, Paiement, ModePaiement | Mohamed |
| `securite` | Hacheur (jBCrypt, coût 12), JwtService | Malek |
| `dao` | ConnexionBD (HikariCP, transactions SERIALIZABLE), un DAO par table | Youssef |
| `service` | AuthService, CompteService, RechercheService, ReservationService, LoueurService, AdminService, BanqueSimulee, DonneesDemo | équipe |
| `api` | Application (démarrage, routes, erreurs), Securite (JWT + rôles), contrôleurs, DTO | équipe |
| `ui/gui` | Interface Swing Garéo (écrans, thème, composants) + `ApiClient` | équipe |
| `config` | Lecture de `config.properties` et des variables d'environnement | équipe |

Bibliothèques : Javalin 6, Jackson, PostgreSQL JDBC, HikariCP, jBCrypt, java-jwt, JUnit 5.

---

## API REST

Préfixe : `/api/v1`. Les routes marquées 🔒 demandent l'en-tête `Authorization: Bearer <jeton>`.

| Écran de l'interface | Routes |
|---|---|
| Connexion / inscription | `POST /auth/connexion`, `POST /auth/inscription`, 🔒 `GET /moi` |
| Profil et véhicules | 🔒 `GET/POST /moi/vehicules`, 🔒 `DELETE /moi/vehicules/{immatriculation}` |
| Résultats de recherche | `GET /places/recherche` (filtre `zone` = destination), `GET /parkings/{id}` |
| Détail et paiement | `GET /places/{id}`, 🔒 `POST /reservations`, 🔒 `POST /reservations/{id}/paiement` |
| Mes réservations | 🔒 `GET /moi/reservations`, 🔒 `GET /reservations/{id}`, 🔒 `POST /reservations/{id}/annulation` |
| Louer ma place | 🔒 `GET /loueur/parkings`, 🔒 `POST /loueur/places`, 🔒 `POST/DELETE /loueur/places/{id}/disponibilites...` |
| Espace loueur | 🔒 `GET /loueur/revenus`, 🔒 `GET /loueur/places`, 🔒 `PUT /loueur/places/{id}` |
| Administration — places | 🔒 `GET /admin/statistiques`, 🔒 `GET /admin/places?aValider=true`, 🔒 `POST /admin/places/{id}/validation` |
| Administration — utilisateurs | 🔒 `GET /admin/utilisateurs`, 🔒 `DELETE /admin/utilisateurs/{id}` |
| Administration — réservations | 🔒 `GET /admin/reservations?statut=`, 🔒 `POST /admin/reservations/{id}/annulation` |

Autres : `GET /sante` (état de l'API), `GET /openapi.yaml` (contrat).

### Conventions JSON

camelCase, dates ISO 8601 avec fuseau (`2026-11-05T14:00:00+01:00`), montants en **centimes**,
énumérations en MAJUSCULES, erreurs `{ "code", "message", "details" }`,
pagination `page` (≥ 1) / `taille` (≤ 100).

---

## Points clés du cahier des charges

- **Mots de passe** : `BCrypt.hashpw(mdp, BCrypt.gensalt(12))`, vérification `BCrypt.checkpw`,
  message neutre « Identifiants incorrects » (même temps de réponse si l'email n'existe pas).
- **Rôles** : `CONDUCTEUR`, `LOUEUR`, `ADMIN`, vérifiés côté serveur à chaque route (403 sinon).
- **Anti-double-réservation** (`ReservationService.creer`) : une transaction `SERIALIZABLE`, verrou `SELECT … FOR UPDATE`
  sur la place puis sur les réservations qui chevauchent ; conflit → rollback + **409** avec les créneaux occupés à jour.
  En dernier rempart, deux contraintes d'exclusion GiST (`tstzrange`) en base : une place / un véhicule
  ne peut pas avoir deux réservations actives qui se chevauchent.
- **Cycle de vie d'une réservation** : `EN_ATTENTE` (place bloquée 15 min) → paiement accepté : `CONFIRMEE` /
  refusé : `ANNULEE` (place libérée) → `TERMINEE` après la fin du créneau. Annulation possible (par le conducteur
  ou un administrateur) tant que le créneau n'a pas commencé, avec remboursement si elle était payée.
- **Banque simulée** : `banque.mode=ACCEPTER|REFUSER|ALEATOIRE`.
- **Modération des places** : une place publiée est `EN_VERIFICATION` ; elle n'apparaît dans la recherche
  qu'après validation (`VALIDEE`) par un administrateur.

---

## Limites connues

Restent des maquettes (hors périmètre du TP côté serveur) : suivi en direct, espace pro, soir de match, vision future,
ainsi que les informations d'accès (étape 2) et les documents (étape 4) de « Louer ma place », que l'API ne stocke pas.
