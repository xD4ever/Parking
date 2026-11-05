-- ============================================================
-- Base de Données - Système de Gestion de Parking Collaboratif
-- Script d'initialisation PostgreSQL pour Docker Compose
-- ============================================================

DROP TABLE IF EXISTS PAIEMENT CASCADE;
DROP TABLE IF EXISTS RESERVATION CASCADE;
DROP TABLE IF EXISTS DISPONIBILITE CASCADE;
DROP TABLE IF EXISTS PLACE_PARKING CASCADE;
DROP TABLE IF EXISTS PARKING CASCADE;
DROP TABLE IF EXISTS VEHICULE CASCADE;
DROP TABLE IF EXISTS UTILISATEUR CASCADE;

-- 1. Table UTILISATEUR
CREATE TABLE UTILISATEUR (
    id_utilisateur SERIAL PRIMARY KEY,
    nom VARCHAR(50) NOT NULL,
    prenom VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    mot_de_passe_hache VARCHAR(255) NOT NULL,
    telephone VARCHAR(20),
    date_inscription TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    role VARCHAR(20) NOT NULL, -- 'CONDUCTEUR', 'LOUEUR', 'ADMIN'
    revenus_totaux DECIMAL(10, 2) DEFAULT 0.00
);

-- 2. Table VEHICULE
CREATE TABLE VEHICULE (
    immatriculation VARCHAR(20) PRIMARY KEY,
    marque VARCHAR(50) NOT NULL,
    modele VARCHAR(50) NOT NULL,
    type_vehicule VARCHAR(20) NOT NULL, -- 'THERMIQUE', 'ELECTRIQUE', 'CAMION'
    id_utilisateur INT NOT NULL,
    CONSTRAINT fk_vehicule_utilisateur
        FOREIGN KEY (id_utilisateur)
        REFERENCES UTILISATEUR(id_utilisateur)
        ON DELETE CASCADE
);

-- 3. Table PARKING
CREATE TABLE PARKING (
    id_parking SERIAL PRIMARY KEY,
    nom VARCHAR(100) NOT NULL,
    adresse VARCHAR(255) NOT NULL,
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION
);

-- 4. Table PLACE_PARKING
CREATE TABLE PLACE_PARKING (
    id_place SERIAL PRIMARY KEY,
    numero VARCHAR(20) NOT NULL,
    type_place VARCHAR(20) NOT NULL, -- 'STANDARD', 'ELECTRIQUE', 'CAMION'
    tarif_horaire DECIMAL(10, 2) NOT NULL,
    actif BOOLEAN DEFAULT TRUE,
    id_parking INT NOT NULL,
    id_loueur INT NOT NULL,
    CONSTRAINT fk_place_parking
        FOREIGN KEY (id_parking)
        REFERENCES PARKING(id_parking)
        ON DELETE CASCADE,
    CONSTRAINT fk_place_loueur
        FOREIGN KEY (id_loueur)
        REFERENCES UTILISATEUR(id_utilisateur)
        ON DELETE CASCADE
);

-- 5. Table DISPONIBILITE
CREATE TABLE DISPONIBILITE (
    id_disponibilite SERIAL PRIMARY KEY,
    date_debut TIMESTAMP NOT NULL,
    date_fin TIMESTAMP NOT NULL,
    recurrente BOOLEAN DEFAULT FALSE,
    id_place INT NOT NULL,
    CONSTRAINT fk_disponibilite_place
        FOREIGN KEY (id_place)
        REFERENCES PLACE_PARKING(id_place)
        ON DELETE CASCADE,
    CONSTRAINT chk_dates_disponibilite
        CHECK (date_fin >= date_debut)
);

-- 6. Table RESERVATION
CREATE TABLE RESERVATION (
    id_reservation SERIAL PRIMARY KEY,
    date_debut TIMESTAMP NOT NULL,
    date_fin TIMESTAMP NOT NULL,
    statut VARCHAR(20) NOT NULL, -- 'EN_ATTENTE', 'CONFIRMEE', 'ANNULEE'
    prix_total DECIMAL(10, 2) NOT NULL,
    id_utilisateur INT NOT NULL,
    immatriculation VARCHAR(20) NOT NULL,
    id_place INT NOT NULL,
    CONSTRAINT fk_reservation_utilisateur
        FOREIGN KEY (id_utilisateur)
        REFERENCES UTILISATEUR(id_utilisateur),
    CONSTRAINT fk_reservation_vehicule
        FOREIGN KEY (immatriculation)
        REFERENCES VEHICULE(immatriculation),
    CONSTRAINT fk_reservation_place
        FOREIGN KEY (id_place)
        REFERENCES PLACE_PARKING(id_place),
    CONSTRAINT chk_dates_reservation
        CHECK (date_fin > date_debut),
    CONSTRAINT chk_prix_reservation
        CHECK (prix_total >= 0)
);

-- 7. Table PAIEMENT
CREATE TABLE PAIEMENT (
    id_paiement SERIAL PRIMARY KEY,
    montant DECIMAL(10, 2) NOT NULL,
    date_paiement TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    mode_paiement VARCHAR(50) NOT NULL, -- 'CARTE_BANCAIRE', 'PAYPAL'
    id_reservation INT NOT NULL UNIQUE,
    CONSTRAINT fk_paiement_reservation
        FOREIGN KEY (id_reservation)
        REFERENCES RESERVATION(id_reservation)
        ON DELETE CASCADE,
    CONSTRAINT chk_montant_paiement
        CHECK (montant >= 0)
);
