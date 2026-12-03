-- ============================================================
-- Runs ONLY the first time the Postgres volume is created.
-- Creates one database per microservice (database-per-service
-- pattern) plus one for Keycloak.
-- To re-run it: docker compose down -v  (this deletes all data!)
-- ============================================================
CREATE DATABASE candidate_db;
CREATE DATABASE job_db;
CREATE DATABASE application_db;
CREATE DATABASE training_db;
CREATE DATABASE reputation_db;
CREATE DATABASE keycloak_db;
