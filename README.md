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
4. [Distribuer l'application à de vrais utilisateurs](#distribuer-lapplication-à-de-vrais-utilisateurs)
5. [Comptes](#comptes)
6. [Configuration](#configuration)
7. [Lancer les tests](#lancer-les-tests)
8. [Architecture](#architecture)
9. [API REST](#api-rest)
10. [Points clés du cahier des charges](#points-clés-du-cahier-des-charges)
11. [Limites connues](#limites-connues)

---

## Fonctionnalités

### Invité (sans compte)
- Chercher un **parking** par destination, date, heure, durée et type de véhicule : chaque résultat indique le nombre
  de places libres adaptées au véhicule et le prix.
- Voir le détail d'un parking (ses places, celles qui conviennent, recharge disponible).
- Pour réserver, voir ses réservations, son profil, l'espace loueur, **ajouter une place** ou l'administration,
  l'invité voit une page « Se connecter / Créer un compte » ; après la connexion, il revient sur l'écran demandé.

### Conducteur
- Inscription et connexion (mot de passe haché avec bcrypt, session par jeton JWT). Mot de passe d'au moins
  **16 caractères avec une minuscule, une majuscule et un caractère spécial**, contrôlé par l'interface et par l'API
  (`400 MOT_DE_PASSE_FAIBLE`) ; la règle vaut aussi pour `ADMIN_MOT_DE_PASSE` quand l'administrateur est créé.
- Gestion de ses véhicules (thermique, électrique, camion) : seules les places compatibles sont proposées.
  Une voiture thermique ne se gare que sur une place standard ; une électrique sur une place standard ou électrique ;
  un camion sur une place camion.
  Plaque française obligatoire, contrôlée par l'interface et par l'API : `AB-123-CD` (SIV) ou `123-ABC-45` (ancien format) ;
  la saisie est tolérante (`ab 123 cd`, `AB123CD`) et enregistrée sous la forme officielle.
- Réservation dans un parking : **une place libre adaptée au véhicule est attribuée** (borne en priorité pour une
  voiture électrique, puis la moins chère), puis paiement (banque simulée). Annulation avec remboursement tant que le
  créneau n'a pas commencé.
- **Choisir sa place exacte : +1 €** (`reservation.supplementChoixPlace`) sur le plan du parking (écran « Choisis ta
  place » : les vraies places du parking sur 3 niveaux, libres ou non). En démonstration
  (`demo.reservationSansPaiement=true`), ce bouton confirme la réservation **sans passer par la banque**.
- « Mes réservations » : réservation en cours ou à venir, historique filtrable, reçus.
- « Supprimer mon compte » (menu du compte) : efface le compte et toutes ses données après confirmation du mot de passe
  (droit à l'effacement, RGPD). Refusé tant qu'une réservation est en cours ou à venir.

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
  DB_USER=postgres;DB_PASSWORD=<mot de passe postgres>;JWT_SECRET=une-longue-chaine-aleatoire-de-32-caracteres-minimum;ADMIN_EMAIL=admin@parking.fr;ADMIN_MOT_DE_PASSE=Admin-Gareo-Secret1!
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

Au premier démarrage sur une base vide, **5 parkings de démonstration** (ceux des maquettes, à Valenciennes, 21 places en
tout) sont créés et déjà validés : la recherche « Gare de Valenciennes » fonctionne tout de suite. Sur une base créée
avec une version précédente (une place par parking), les places manquantes sont ajoutées au démarrage.
Désactivable avec `DEMO_DONNEES=false`.

---

## Distribuer l'application à de vrais utilisateurs

Pour de vrais utilisateurs, les deux moitiés de l'application sont séparées :

```
PC des utilisateurs : Gareo.exe (interface seule, Java inclus)
        │  HTTPS
        ▼
Serveur Linux : Caddy (certificat HTTPS automatique) ──> API Garéo ──> PostgreSQL (+ sauvegarde chaque nuit)
```

### 1. Mettre l'API en ligne

Il faut un serveur Linux joignable sur Internet (VPS OVH, Hetzner, Scaleway...) avec Docker, et un nom de domaine
(ex. `api.mon-domaine.fr`) dont l'enregistrement DNS **A** pointe vers l'adresse IP du serveur.

```bash
git clone <ce dépôt> gareo && cd gareo/deploy
cp .env.example .env          # remplir DOMAINE, DB_PASSWORD, JWT_SECRET, ADMIN_EMAIL, ADMIN_MOT_DE_PASSE
                              # (secrets : openssl rand -base64 48)
docker compose -f docker-compose.prod.yml up -d --build
curl https://api.mon-domaine.fr/api/v1/sante        # {"statut":"OK"}
```

[`deploy/docker-compose.prod.yml`](deploy/docker-compose.prod.yml) démarre :

| Service | Rôle |
|---|---|
| `caddy` | Seul service exposé (ports 80 / 443). Obtient et renouvelle le certificat HTTPS (Let's Encrypt), ajoute les en-têtes de sécurité ([`deploy/Caddyfile`](deploy/Caddyfile)). |
| `api` | L'image du [`Dockerfile`](Dockerfile), en mode `--api`, avec `PROXY_CONFIANCE=true` et sans places de démonstration. |
| `postgres` | La base, jamais exposée sur Internet. |
| `sauvegarde` | `pg_dump` compressé chaque nuit (3 h UTC) dans le volume `sauvegardes`, 14 jours gardés. |

Mettre à jour après un `git pull` : `docker compose -f docker-compose.prod.yml up -d --build api`.
Restaurer une sauvegarde : `gunzip -c parking_db-AAAA-MM-JJ.sql.gz | docker compose -f docker-compose.prod.yml exec -T postgres psql -U parking_user parking_db`.

### 2. Construire Gareo.exe

Sur un PC Windows avec un JDK 17+ (celui d'IntelliJ suffit) :

```powershell
# Dossier portable : target\dist\Gareo\Gareo.exe + target\dist\Gareo-1.0.0-windows.zip à partager
.\packaging\construire-exe.ps1 -ApiUrl https://api.mon-domaine.fr/api/v1

# Installateur Gareo-1.0.0.exe (raccourcis, désinstallation) : demande le WiX Toolset (https://wixtoolset.org)
.\packaging\construire-exe.ps1 -ApiUrl https://api.mon-domaine.fr/api/v1 -Type exe -Version 1.0.0
```

- L'exe lance l'interface seule (`--gui`) et se connecte à l'adresse donnée par `-ApiUrl`, fixée à la construction.
  Les utilisateurs n'installent pas Java et ne configurent rien. Pour tester sur une autre API sans reconstruire :
  variable d'environnement `API_URL`.
- Sans `-ApiUrl`, l'exe vise `http://localhost:7070/api/v1` (pour tester avec l'API lancée sur le PC).
- Le runtime Java embarqué est réduit aux modules utiles (environ 95 Mo installé, 38 Mo zippé).
- Icône : [`packaging/gareo.ico`](packaging/gareo.ico), régénérée par `python packaging/generer-icone.py`.
- À chaque nouvelle version, augmenter `-Version` : l'installateur remplace alors l'ancienne version.
- Windows SmartScreen affiche un avertissement pour un exe non signé (« Informations complémentaires → Exécuter quand même »).
  Pour le supprimer, il faut signer l'exe avec un certificat de signature de code (payant).

### 3. Avant d'ouvrir au public

- [ ] `DEMO_DONNEES=false` et `BANQUE_MODE` choisi : **les paiements sont encore simulés**, aucun argent ne circule.
- [ ] Secrets longs et aléatoires dans `deploy/.env` (jamais commité) ; mot de passe administrateur fort.
- [ ] `-ApiUrl` en `https://` (le script avertit sinon : les mots de passe circuleraient en clair).
- [ ] Vérifier qu'une sauvegarde apparaît bien le lendemain : `docker compose -f docker-compose.prod.yml exec sauvegarde ls /sauvegardes`.
- [ ] Rédiger les mentions légales, CGU et la politique de confidentialité (données personnelles collectées : nom,
      email, téléphone, plaques d'immatriculation, réservations).

---

## Comptes

| Compte | Comment l'obtenir |
|---|---|
| **Administrateur** | Créé au démarrage à partir de `ADMIN_EMAIL` / `ADMIN_MOT_DE_PASSE` s'il n'existe pas encore (ex. `admin@parking.fr` / `Admin-Gareo-Secret1!`). Il n'est pas possible de créer un administrateur depuis l'inscription. |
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
| `securite.connexion.maxParEmail` | `SECURITE_CONNEXION_MAX_PAR_EMAIL` | `5` | Connexions ratées par email avant blocage 15 min (429) |
| `securite.connexion.maxParIp` | `SECURITE_CONNEXION_MAX_PAR_IP` | `30` | Connexions ratées par adresse IP avant blocage 15 min |
| `securite.inscription.maxParIp` | `SECURITE_INSCRIPTION_MAX_PAR_IP` | `10` | Inscriptions par adresse IP et par heure |
| `proxy.confiance` | `PROXY_CONFIANCE` | `false` | `true` derrière un proxy HTTPS : l'adresse du client est lue dans `X-Forwarded-For`. À laisser `false` si l'API est exposée directement. |
| `reservation.attente.minutes` | `RESERVATION_ATTENTE_MINUTES` | `15` | Temps pour payer avant que la place soit libérée |
| `reservation.supplementChoixPlace` | `RESERVATION_SUPPLEMENT_CHOIX_PLACE` | `1.00` | Supplément (€) pour choisir sa place exacte |
| `demo.reservationSansPaiement` | `DEMO_RESERVATION_SANS_PAIEMENT` | `true` | Démo : le choix de la place confirme sans banque. **false en production.** |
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
  créneaux récurrents, calcul des prix, limiteur de tentatives, format des plaques, règle des mots de passe.
- **`ApiIntegrationTest`** : démarre le vrai serveur sur la base **`parking_test`, vidée à chaque lancement**, et teste
  inscription / connexion, contrôle des rôles, recherche, réservation et paiement, paiement refusé,
  double réservation (409), 10 réservations simultanées (une seule gagne), annulation et remboursement,
  liste / annulation des réservations par l'administrateur, blocage après 5 connexions ratées (429)
  et suppression de son propre compte.

Si la base de test n'est pas joignable, les tests d'intégration sont **ignorés** (et non en échec).
Vérifier que `ApiIntegrationTest` exécute bien **19 tests** (**83 tests** au total).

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
| Connexion / inscription | `POST /auth/connexion`, `POST /auth/inscription`, 🔒 `GET /moi`, 🔒 `POST /moi/suppression` |
| Profil et véhicules | 🔒 `GET/POST /moi/vehicules`, 🔒 `DELETE /moi/vehicules/{immatriculation}` |
| Résultats de recherche | `GET /parkings/recherche` (un résultat par parking ; filtre `zone` = destination) |
| Détail du parking et paiement | `GET /parkings/{id}/disponibilite`, 🔒 `POST /reservations` (`parkingId` : place attribuée), 🔒 `POST /reservations/{id}/paiement` |
| Choisir sa place (+1 €) | `GET /parkings/{id}/disponibilite`, 🔒 `POST /reservations` (`placeId` + `choixPlace: true`), 🔒 `POST /reservations/{id}/confirmation-demo` (démo) |
| Mes réservations | 🔒 `GET /moi/reservations`, 🔒 `GET /reservations/{id}`, 🔒 `POST /reservations/{id}/annulation` |
| Louer ma place | 🔒 `GET /loueur/parkings`, 🔒 `POST /loueur/places`, 🔒 `POST/DELETE /loueur/places/{id}/disponibilites...` |
| Espace loueur | 🔒 `GET /loueur/revenus`, 🔒 `GET /loueur/places`, 🔒 `PUT /loueur/places/{id}` |
| Administration — places | 🔒 `GET /admin/statistiques`, 🔒 `GET /admin/places?aValider=true`, 🔒 `POST /admin/places/{id}/validation` |
| Administration — utilisateurs | 🔒 `GET /admin/utilisateurs`, 🔒 `DELETE /admin/utilisateurs/{id}` |
| Administration — réservations | 🔒 `GET /admin/reservations?statut=`, 🔒 `POST /admin/reservations/{id}/annulation` |

Autres : `GET /places/recherche` et `GET /places/{id}` (recherche place par place), `GET /parkings/{id}`,
`GET /sante` (état de l'API), `GET /openapi.yaml` (contrat).

### Conventions JSON

camelCase, dates ISO 8601 avec fuseau (`2026-11-05T14:00:00+01:00`), montants en **centimes**,
énumérations en MAJUSCULES, erreurs `{ "code", "message", "details" }`,
pagination `page` (≥ 1) / `taille` (≤ 100).

---

## Points clés du cahier des charges

- **Mots de passe** : `BCrypt.hashpw(mdp, BCrypt.gensalt(12))`, vérification `BCrypt.checkpw`,
  message neutre « Identifiants incorrects » (même temps de réponse si l'email n'existe pas).
- **Force brute** : 5 connexions ratées pour un même email (ou 30 pour une même adresse IP) bloquent les essais
  15 minutes (**429** `TROP_DE_TENTATIVES`) ; inscriptions limitées à 10 par heure et par adresse IP.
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

- **Paiements simulés** (`BanqueSimulee`) : aucun prestataire de paiement réel (Stripe...) n'est branché.
- **Pas d'email** : ni vérification de l'adresse à l'inscription, ni « mot de passe oublié ».
- **Une seule instance de l'API** : les compteurs de tentatives de connexion sont en mémoire.
- Restent des maquettes (hors périmètre du TP côté serveur) : suivi en direct, espace pro, soir de match, vision future,
  ainsi que les informations d'accès (étape 2) et les documents (étape 4) de « Louer ma place », que l'API ne stocke pas.
