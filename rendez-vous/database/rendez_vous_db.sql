-- Base de donnees du microservice Rendez-vous (MySQL 8)
CREATE DATABASE IF NOT EXISTS rendez_vous_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE rendez_vous_db;

DROP TABLE IF EXISTS participants_rdv;
DROP TABLE IF EXISTS rendez_vous;

CREATE TABLE rendez_vous (
  id              CHAR(36)     NOT NULL,
  candidature_id  CHAR(36)     NOT NULL,
  debut           DATETIME(6)  NOT NULL,
  fin             DATETIME(6)  NOT NULL,
  statut          VARCHAR(20)  NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT chk_rdv_statut CHECK (statut IN ('PLANIFIE','ANNULE','TERMINE')),
  CONSTRAINT chk_rdv_dates  CHECK (fin > debut),
  INDEX idx_rdv_candidature (candidature_id),
  INDEX idx_rdv_statut (statut)
) ENGINE=InnoDB;

CREATE TABLE participants_rdv (
  id          CHAR(36)    NOT NULL,
  rdv_id      CHAR(36)    NOT NULL,
  compte_id   CHAR(36)    NOT NULL,
  role        VARCHAR(20) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_participant_rdv FOREIGN KEY (rdv_id)
      REFERENCES rendez_vous (id) ON DELETE CASCADE,
  CONSTRAINT chk_participant_role CHECK (role IN ('CANDIDAT','RECRUTEUR')),
  -- chaque role apparait une seule fois par rendez-vous
  CONSTRAINT uq_rdv_role UNIQUE (rdv_id, role),
  INDEX idx_participant_compte (compte_id)
) ENGINE=InnoDB;

-- Donnees de test
INSERT INTO rendez_vous (id, candidature_id, debut, fin, statut) VALUES
('11111111-1111-1111-1111-111111111111','aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
 '2027-01-15 09:00:00','2027-01-15 10:00:00','PLANIFIE');
INSERT INTO participants_rdv (id, rdv_id, compte_id, role) VALUES
('22222222-2222-2222-2222-222222222221','11111111-1111-1111-1111-111111111111','bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb','CANDIDAT'),
('22222222-2222-2222-2222-222222222222','11111111-1111-1111-1111-111111111111','cccccccc-cccc-cccc-cccc-cccccccccccc','RECRUTEUR');
