-- Base du microservice Favoris (MySQL 8 - XAMPP / WAMP)
-- Facultatif : Hibernate crée aussi les tables au démarrage (ddl-auto=update).
-- Exécution : mysql -u root -p < database/favoris_db.sql

CREATE DATABASE IF NOT EXISTS favoris_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE favoris_db;

CREATE TABLE IF NOT EXISTS listes_favoris (
    id            CHAR(36)    NOT NULL,
    candidat_id   CHAR(36)    NOT NULL,
    nom           VARCHAR(80) NOT NULL,
    date_creation DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_liste_candidat_nom UNIQUE (candidat_id, nom)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS favoris (
    id         CHAR(36)    NOT NULL,
    liste_id   CHAR(36)    NOT NULL,
    annonce_id CHAR(36)    NOT NULL,
    date_ajout DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_favori_liste_annonce UNIQUE (liste_id, annonce_id),
    CONSTRAINT fk_favori_liste FOREIGN KEY (liste_id) REFERENCES listes_favoris (id)
) ENGINE = InnoDB;

-- Données d'exemple : une liste « Stages » pour le candidat 1111...
INSERT IGNORE INTO listes_favoris (id, candidat_id, nom, date_creation) VALUES
    ('b0000000-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 'Stages', NOW(6));
