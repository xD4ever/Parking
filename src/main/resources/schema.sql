-- ============================================================
-- Base de données PostgreSQL - Application de parking
-- Conforme au cahier des charges (section 6.1) : 7 tables.
-- Script idempotent (IF NOT EXISTS) : il peut être rejoué à chaque démarrage.
-- Pour repartir de zéro : exécuter d'abord reset.sql.
-- Responsable : Youssef
-- ============================================================

-- Nécessaire pour combiner "=" (entier/texte) et "&&" (intervalles) dans une contrainte d'exclusion GiST
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- 1. UTILISATEUR : héritage Utilisateur -> Loueur / Administrateur en table unique (colonne role)
CREATE TABLE IF NOT EXISTS UTILISATEUR (
    id_utilisateur      INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nom                 VARCHAR(50)  NOT NULL,
    prenom              VARCHAR(50)  NOT NULL,
    email               VARCHAR(100) NOT NULL,
    mot_de_passe_hache  VARCHAR(72)  NOT NULL,          -- empreinte bcrypt (60 caractères, sel inclus)
    telephone           VARCHAR(20),
    date_inscription    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    role                VARCHAR(20)  NOT NULL DEFAULT 'CONDUCTEUR',
    revenus_totaux      NUMERIC(10, 2) NOT NULL DEFAULT 0,
    CONSTRAINT uq_utilisateur_email UNIQUE (email),
    CONSTRAINT ck_utilisateur_role CHECK (role IN ('CONDUCTEUR', 'LOUEUR', 'ADMIN')),
    CONSTRAINT ck_utilisateur_revenus CHECK (revenus_totaux >= 0)
);

-- 2. VEHICULE
CREATE TABLE IF NOT EXISTS VEHICULE (
    immatriculation  VARCHAR(20) PRIMARY KEY,
    marque           VARCHAR(50) NOT NULL,
    modele           VARCHAR(50) NOT NULL,
    type_vehicule    VARCHAR(20) NOT NULL,
    id_utilisateur   INTEGER     NOT NULL REFERENCES UTILISATEUR (id_utilisateur) ON DELETE CASCADE,
    CONSTRAINT ck_vehicule_type CHECK (type_vehicule IN ('THERMIQUE', 'ELECTRIQUE', 'CAMION'))
);
CREATE INDEX IF NOT EXISTS idx_vehicule_utilisateur ON VEHICULE (id_utilisateur);
-- Mise à jour d'une base existante (CREATE TABLE IF NOT EXISTS ne touche pas une table existante) :
-- le type NORMALE n'existe plus, une voiture « normale » est une voiture thermique.
ALTER TABLE VEHICULE DROP CONSTRAINT IF EXISTS ck_vehicule_type;
UPDATE VEHICULE SET type_vehicule = 'THERMIQUE' WHERE type_vehicule = 'NORMALE';
ALTER TABLE VEHICULE ADD CONSTRAINT ck_vehicule_type CHECK (type_vehicule IN ('THERMIQUE', 'ELECTRIQUE', 'CAMION'));

-- 3. PARKING
CREATE TABLE IF NOT EXISTS PARKING (
    id_parking  INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nom         VARCHAR(100) NOT NULL,
    adresse     VARCHAR(255) NOT NULL,
    latitude    DOUBLE PRECISION,
    longitude   DOUBLE PRECISION,
    CONSTRAINT ck_parking_latitude CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_parking_longitude CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180)
);
CREATE INDEX IF NOT EXISTS idx_parking_position ON PARKING (latitude, longitude);

-- 4. PLACE_PARKING
--    statut_validation : modération par l'administrateur (EN_VERIFICATION -> VALIDEE / REFUSEE)
--    mis_a_jour_le     : fraîcheur des données pour le front (pas de WebSocket)
CREATE TABLE IF NOT EXISTS PLACE_PARKING (
    id_place           INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    numero             VARCHAR(20)    NOT NULL,
    type_place         VARCHAR(20)    NOT NULL,
    tarif_horaire      NUMERIC(10, 2) NOT NULL,
    actif              BOOLEAN        NOT NULL DEFAULT TRUE,
    id_parking         INTEGER        NOT NULL REFERENCES PARKING (id_parking) ON DELETE CASCADE,
    id_loueur          INTEGER        NOT NULL REFERENCES UTILISATEUR (id_utilisateur) ON DELETE CASCADE,
    statut_validation  VARCHAR(20)    NOT NULL DEFAULT 'EN_VERIFICATION',
    mis_a_jour_le      TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT ck_place_type CHECK (type_place IN ('STANDARD', 'ELECTRIQUE', 'CAMION')),
    CONSTRAINT ck_place_tarif CHECK (tarif_horaire >= 0),
    CONSTRAINT ck_place_validation CHECK (statut_validation IN ('EN_VERIFICATION', 'VALIDEE', 'REFUSEE')),
    CONSTRAINT uq_place_numero UNIQUE (id_parking, numero)
);
CREATE INDEX IF NOT EXISTS idx_place_loueur ON PLACE_PARKING (id_loueur);
CREATE INDEX IF NOT EXISTS idx_place_parking ON PLACE_PARKING (id_parking);
CREATE INDEX IF NOT EXISTS idx_place_recherche ON PLACE_PARKING (type_place) WHERE actif AND statut_validation = 'VALIDEE';

-- 5. DISPONIBILITE (recurrente = le créneau se répète chaque semaine à partir de date_debut)
CREATE TABLE IF NOT EXISTS DISPONIBILITE (
    id_disponibilite  INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    date_debut        TIMESTAMPTZ NOT NULL,
    date_fin          TIMESTAMPTZ NOT NULL,
    recurrente        BOOLEAN     NOT NULL DEFAULT FALSE,
    id_place          INTEGER     NOT NULL REFERENCES PLACE_PARKING (id_place) ON DELETE CASCADE,
    CONSTRAINT ck_dispo_dates CHECK (date_fin > date_debut),
    CONSTRAINT ck_dispo_recurrente CHECK (NOT recurrente OR date_fin - date_debut <= INTERVAL '7 days')
);
CREATE INDEX IF NOT EXISTS idx_dispo_place ON DISPONIBILITE (id_place);

-- 6. RESERVATION
--    cree_le       : sert à faire expirer une réservation EN_ATTENTE jamais payée
--    Les deux contraintes d'exclusion sont le DERNIER rempart contre la double réservation,
--    en plus du verrou SELECT ... FOR UPDATE posé par l'application :
--      * une place ne peut pas avoir deux réservations actives qui se chevauchent ;
--      * un véhicule ne peut pas avoir deux réservations actives qui se chevauchent.
CREATE TABLE IF NOT EXISTS RESERVATION (
    id_reservation   INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    date_debut       TIMESTAMPTZ    NOT NULL,
    date_fin         TIMESTAMPTZ    NOT NULL,
    statut           VARCHAR(20)    NOT NULL DEFAULT 'EN_ATTENTE',
    prix_total       NUMERIC(10, 2) NOT NULL,
    id_utilisateur   INTEGER        NOT NULL REFERENCES UTILISATEUR (id_utilisateur) ON DELETE CASCADE,
    immatriculation  VARCHAR(20)    NOT NULL REFERENCES VEHICULE (immatriculation) ON DELETE CASCADE,
    id_place         INTEGER        NOT NULL REFERENCES PLACE_PARKING (id_place) ON DELETE CASCADE,
    cree_le          TIMESTAMPTZ    NOT NULL DEFAULT now(),
    mis_a_jour_le    TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT ck_reservation_dates CHECK (date_fin > date_debut),
    CONSTRAINT ck_reservation_statut CHECK (statut IN ('EN_ATTENTE', 'CONFIRMEE', 'ANNULEE', 'TERMINEE')),
    CONSTRAINT ck_reservation_prix CHECK (prix_total >= 0),
    CONSTRAINT excl_reservation_place EXCLUDE USING gist (
        id_place WITH =,
        tstzrange(date_debut, date_fin, '[)') WITH &&
    ) WHERE (statut IN ('EN_ATTENTE', 'CONFIRMEE')),
    CONSTRAINT excl_reservation_vehicule EXCLUDE USING gist (
        immatriculation WITH =,
        tstzrange(date_debut, date_fin, '[)') WITH &&
    ) WHERE (statut IN ('EN_ATTENTE', 'CONFIRMEE'))
);
CREATE INDEX IF NOT EXISTS idx_reservation_utilisateur ON RESERVATION (id_utilisateur, date_debut DESC);
CREATE INDEX IF NOT EXISTS idx_reservation_place ON RESERVATION (id_place, date_debut);
CREATE INDEX IF NOT EXISTS idx_reservation_attente ON RESERVATION (cree_le) WHERE statut = 'EN_ATTENTE';

-- 7. PAIEMENT (0..1 par réservation : seul un paiement accepté est enregistré)
CREATE TABLE IF NOT EXISTS PAIEMENT (
    id_paiement     INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    montant         NUMERIC(10, 2) NOT NULL,
    date_paiement   TIMESTAMPTZ    NOT NULL DEFAULT now(),
    mode_paiement   VARCHAR(30)    NOT NULL,
    id_reservation  INTEGER        NOT NULL REFERENCES RESERVATION (id_reservation) ON DELETE CASCADE,
    CONSTRAINT uq_paiement_reservation UNIQUE (id_reservation),
    CONSTRAINT ck_paiement_montant CHECK (montant >= 0)
);
