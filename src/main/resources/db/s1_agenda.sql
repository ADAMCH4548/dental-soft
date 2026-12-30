USE dentalProAuthDB;

CREATE TABLE IF NOT EXISTS appointment (
    id                  BIGINT NOT NULL AUTO_INCREMENT,
    medical_record_id   BIGINT NOT NULL,
    doctor_id           BIGINT NOT NULL,
    start_time          DATETIME NOT NULL,
    end_time            DATETIME NOT NULL,
    reason              VARCHAR(255),
    status              ENUM('PLANNED', 'CANCELLED') NOT NULL DEFAULT 'PLANNED',
    admin_notes         VARCHAR(500),
    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
                        ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_appointment PRIMARY KEY (id),
    -- Référencée par consultation : garde dossier et médecin cohérents.
    CONSTRAINT uk_appointment_identity UNIQUE (id, medical_record_id, doctor_id),
    CONSTRAINT fk_appointment_record
        FOREIGN KEY (medical_record_id) REFERENCES dossiers_medicaux (id_dossier)
        ON DELETE RESTRICT,
    CONSTRAINT fk_appointment_doctor
        FOREIGN KEY (doctor_id) REFERENCES medecins (id_utilisateur)
        ON DELETE RESTRICT,
    CONSTRAINT chk_appointment_times CHECK (end_time > start_time),
    INDEX idx_appointment_doctor_status_time (doctor_id, status, start_time, end_time),
    INDEX idx_appointment_record_time (medical_record_id, start_time)
);

CREATE TABLE IF NOT EXISTS consultation (
    id                  BIGINT NOT NULL AUTO_INCREMENT,
    medical_record_id   BIGINT NOT NULL,
    appointment_id      BIGINT NULL,            -- NULL = consultation sans rendez-vous
    doctor_id           BIGINT NOT NULL,
    consultation_date   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reason              TEXT,
    observations        TEXT,
    diagnosis           TEXT,
    status              ENUM('IN_PROGRESS', 'VALIDATED') NOT NULL DEFAULT 'IN_PROGRESS',
    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
                        ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_consultation PRIMARY KEY (id),
    CONSTRAINT uk_consultation_appointment UNIQUE (appointment_id),
    CONSTRAINT fk_consultation_record
        FOREIGN KEY (medical_record_id) REFERENCES dossiers_medicaux (id_dossier)
        ON DELETE RESTRICT,
    CONSTRAINT fk_consultation_doctor
        FOREIGN KEY (doctor_id) REFERENCES medecins (id_utilisateur)
        ON DELETE RESTRICT,
    -- Non vérifiée quand appointment_id est NULL (MATCH SIMPLE).
    -- Sinon, le rendez-vous doit appartenir au même dossier et au même médecin.
    CONSTRAINT fk_consultation_appointment
        FOREIGN KEY (appointment_id, medical_record_id, doctor_id)
        REFERENCES appointment (id, medical_record_id, doctor_id)
        ON DELETE RESTRICT,
    INDEX idx_consultation_record_date (medical_record_id, consultation_date),
    INDEX idx_consultation_doctor_date (doctor_id, consultation_date),
    INDEX idx_consultation_status (status)
);

INSERT IGNORE INTO privileges (code, libelle) VALUES
    ('APPOINTMENT_READ', 'Consulter le planning'),
    ('APPOINTMENT_MANAGE', 'Gérer les rendez-vous');
INSERT IGNORE INTO role_privileges (id_role, id_privilege)
SELECT r.id_role, p.id_privilege FROM roles r CROSS JOIN privileges p
WHERE r.type IN ('MEDECIN', 'SECRETAIRE') AND p.code IN ('APPOINTMENT_READ', 'APPOINTMENT_MANAGE');
