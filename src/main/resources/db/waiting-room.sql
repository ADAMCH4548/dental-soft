USE dentalProAuthDB;

-- Une seule présence active par dossier. Les appels restent visibles jusqu'à confirmation.
CREATE TABLE IF NOT EXISTS waiting_entry (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    medical_record_id BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    appointment_id BIGINT NULL,
    reason VARCHAR(255),
    arrived_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    called_at DATETIME NULL,
    active BOOLEAN DEFAULT TRUE,
    acknowledged BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_waiting_record UNIQUE (medical_record_id, active),
    CONSTRAINT fk_waiting_record FOREIGN KEY (medical_record_id)
        REFERENCES dossiers_medicaux (id_dossier) ON DELETE CASCADE,
    CONSTRAINT fk_waiting_doctor FOREIGN KEY (doctor_id) REFERENCES medecins (id_utilisateur),
    CONSTRAINT fk_waiting_appointment FOREIGN KEY (appointment_id) REFERENCES appointment (id)
);
