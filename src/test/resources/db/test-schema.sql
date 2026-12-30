-- Reduced copy of src/main/resources/db/schema.sql for H2 (tests only).
-- Only the tables the invoice repositories touch, without MySQL-only syntax
-- (ENUM, ON UPDATE). Keep the invoice / invoice_line columns and CHECK
-- constraints identical to the real schema. The foreign keys to utilisateurs
-- and medecins are omitted: those tables belong to the authentication module.

CREATE TABLE patients (
    id_patient  BIGINT AUTO_INCREMENT PRIMARY KEY,
    nom         VARCHAR(100) NOT NULL
);

CREATE TABLE dossiers_medicaux (
    id_dossier  BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_patient  BIGINT NOT NULL,
    CONSTRAINT uk_dossiers_medicaux_patient UNIQUE (id_patient),
    CONSTRAINT fk_dossiers_medicaux_patient
        FOREIGN KEY (id_patient) REFERENCES patients (id_patient)
);

CREATE TABLE consultation (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    medical_record_id   BIGINT NOT NULL,
    doctor_id           BIGINT NOT NULL,
    status              VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    CONSTRAINT chk_consultation_status
        CHECK (status IN ('IN_PROGRESS', 'VALIDATED')),
    CONSTRAINT fk_consultation_record
        FOREIGN KEY (medical_record_id) REFERENCES dossiers_medicaux (id_dossier)
);

CREATE TABLE procedure_catalog (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    label            VARCHAR(150) NOT NULL,
    reference_price  DECIMAL(12, 2) NOT NULL,
    CONSTRAINT uk_procedure_catalog_label UNIQUE (label)
);

CREATE TABLE consultation_procedure (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    consultation_id  BIGINT NOT NULL,
    procedure_id     BIGINT NOT NULL,
    procedure_label  VARCHAR(150) NOT NULL,
    quantity         INT NOT NULL DEFAULT 1,
    applied_price    DECIMAL(12, 2) NOT NULL,
    CONSTRAINT chk_consultation_procedure_quantity CHECK (quantity > 0),
    CONSTRAINT chk_consultation_procedure_price CHECK (applied_price >= 0),
    CONSTRAINT fk_consultation_procedure_consultation
        FOREIGN KEY (consultation_id) REFERENCES consultation (id),
    CONSTRAINT fk_consultation_procedure_catalog
        FOREIGN KEY (procedure_id) REFERENCES procedure_catalog (id)
);

CREATE TABLE invoice (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    number           VARCHAR(40) NOT NULL,
    consultation_id  BIGINT NOT NULL,
    invoice_date     TIMESTAMP NOT NULL,
    total_amount     DECIMAL(12, 2) NOT NULL,
    status           VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    author_id        BIGINT NOT NULL,
    validated_at     TIMESTAMP NULL,
    CONSTRAINT uk_invoice_number UNIQUE (number),
    CONSTRAINT uk_invoice_consultation UNIQUE (consultation_id),
    CONSTRAINT fk_invoice_consultation
        FOREIGN KEY (consultation_id) REFERENCES consultation (id),
    CONSTRAINT chk_invoice_total CHECK (total_amount >= 0),
    CONSTRAINT chk_invoice_status CHECK (status IN ('DRAFT', 'VALIDATED')),
    CONSTRAINT chk_invoice_validation CHECK (
        (status = 'DRAFT' AND validated_at IS NULL) OR
        (status = 'VALIDATED' AND validated_at IS NOT NULL)
    )
);

CREATE TABLE invoice_line (
    id                         BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_id                 BIGINT NOT NULL,
    consultation_procedure_id  BIGINT NOT NULL,
    label                      VARCHAR(150) NOT NULL,
    quantity                   INT NOT NULL,
    unit_price                 DECIMAL(12, 2) NOT NULL,
    line_amount                DECIMAL(12, 2) NOT NULL,
    CONSTRAINT uk_invoice_line_procedure UNIQUE (consultation_procedure_id),
    CONSTRAINT fk_invoice_line_invoice
        FOREIGN KEY (invoice_id) REFERENCES invoice (id),
    CONSTRAINT fk_invoice_line_procedure
        FOREIGN KEY (consultation_procedure_id)
        REFERENCES consultation_procedure (id),
    CONSTRAINT chk_invoice_line_quantity CHECK (quantity > 0),
    CONSTRAINT chk_invoice_line_price CHECK (unit_price >= 0),
    CONSTRAINT chk_invoice_line_amount CHECK (line_amount = quantity * unit_price)
);
