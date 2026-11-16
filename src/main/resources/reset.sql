-- ============================================================
-- Supprime toutes les tables (à lancer avant schema.sql pour repartir de zéro).
-- ATTENTION : efface toutes les données.
-- ============================================================
DROP TABLE IF EXISTS PAIEMENT CASCADE;
DROP TABLE IF EXISTS RESERVATION CASCADE;
DROP TABLE IF EXISTS DISPONIBILITE CASCADE;
DROP TABLE IF EXISTS PLACE_PARKING CASCADE;
DROP TABLE IF EXISTS PARKING CASCADE;
DROP TABLE IF EXISTS VEHICULE CASCADE;
DROP TABLE IF EXISTS UTILISATEUR CASCADE;
