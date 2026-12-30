USE dentalProAuthDB;

CREATE TABLE IF NOT EXISTS medical_document (
    id               BIGINT NOT NULL AUTO_INCREMENT,
    consultation_id  BIGINT NOT NULL,
    type             ENUM('PRESCRIPTION', 'CERTIFICATE') NOT NULL,
    content          TEXT NOT NULL,
    rest_days        INT NOT NULL DEFAULT 0,
    created_at       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_medical_document PRIMARY KEY (id),
    CONSTRAINT fk_medical_document_consultation
        FOREIGN KEY (consultation_id) REFERENCES consultation (id) ON DELETE RESTRICT
);
