-- ============================================================
-- Base de Données - Système de Gestion de Parking Collaboratif
-- Conforme au Cahier des Charges (Section 6.1)
-- ============================================================

DROP TABLE IF EXISTS PAIEMENT;
DROP TABLE IF EXISTS RESERVATION;
DROP TABLE IF EXISTS DISPONIBILITE;
DROP TABLE IF EXISTS PLACE_PARKING;
DROP TABLE IF EXISTS PARKING;
DROP TABLE IF EXISTS VEHICULE;
DROP TABLE IF EXISTS UTILISATEUR;

-- 1. Table UTILISATEUR
CREATE TABLE UTILISATEUR (
    id_utilisateur INT PRIMARY KEY AUTO_INCREMENT,
    nom VARCHAR(50) NOT NULL,
    prenom VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    mot_de_passe_hache VARCHAR(255) NOT NULL,
    telephone VARCHAR(20),
    date_inscription DATETIME DEFAULT CURRENT_TIMESTAMP,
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
    FOREIGN KEY (id_utilisateur) REFERENCES UTILISATEUR(id_utilisateur) ON DELETE CASCADE
);

-- 3. Table PARKING
CREATE TABLE PARKING (
    id_parking INT PRIMARY KEY AUTO_INCREMENT,
    nom VARCHAR(100) NOT NULL,
    adresse VARCHAR(255) NOT NULL,
    latitude DOUBLE,
    longitude DOUBLE
);

-- 4. Table PLACE_PARKING
CREATE TABLE PLACE_PARKING (
    id_place INT PRIMARY KEY AUTO_INCREMENT,
    numero VARCHAR(20) NOT NULL,
    type_place VARCHAR(20) NOT NULL, -- 'STANDARD', 'ELECTRIQUE', 'CAMION'
    tarif_horaire DECIMAL(10, 2) NOT NULL,
    actif BOOLEAN DEFAULT TRUE,
    id_parking INT NOT NULL,
    id_loueur INT NOT NULL,
    FOREIGN KEY (id_parking) REFERENCES PARKING(id_parking) ON DELETE CASCADE,
    FOREIGN KEY (id_loueur) REFERENCES UTILISATEUR(id_utilisateur) ON DELETE CASCADE
);

-- 5. Table DISPONIBILITE
CREATE TABLE DISPONIBILITE (
    id_disponibilite INT PRIMARY KEY AUTO_INCREMENT,
    date_debut DATETIME NOT NULL,
    date_fin DATETIME NOT NULL,
    recurrente BOOLEAN DEFAULT FALSE,
    id_place INT NOT NULL,
    FOREIGN KEY (id_place) REFERENCES PLACE_PARKING(id_place) ON DELETE CASCADE
);

-- 6. Table RESERVATION
CREATE TABLE RESERVATION (
    id_reservation INT PRIMARY KEY AUTO_INCREMENT,
    date_debut DATETIME NOT NULL,
    date_fin DATETIME NOT NULL,
    statut VARCHAR(20) NOT NULL, -- 'EN_ATTENTE', 'CONFIRMEE', 'ANNULEE'
    prix_total DECIMAL(10, 2) NOT NULL,
    id_utilisateur INT NOT NULL,
    immatriculation VARCHAR(20) NOT NULL,
    id_place INT NOT NULL,
    FOREIGN KEY (id_utilisateur) REFERENCES UTILISATEUR(id_utilisateur),
    FOREIGN KEY (immatriculation) REFERENCES VEHICULE(immatriculation),
    FOREIGN KEY (id_place) REFERENCES PLACE_PARKING(id_place)
);

-- 7. Table PAIEMENT
CREATE TABLE PAIEMENT (
    id_paiement INT PRIMARY KEY AUTO_INCREMENT,
    montant DECIMAL(10, 2) NOT NULL,
    date_paiement DATETIME DEFAULT CURRENT_TIMESTAMP,
    mode_paiement VARCHAR(50) NOT NULL, -- 'CARTE_BANCAIRE', 'PAYPAL', etc.
    id_reservation INT NOT NULL UNIQUE,
    FOREIGN KEY (id_reservation) REFERENCES RESERVATION(id_reservation) ON DELETE CASCADE
);
