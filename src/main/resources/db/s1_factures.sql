USE dentalProAuthDB;

CREATE TABLE IF NOT EXISTS consultation_procedure (
    id                  BIGINT NOT NULL AUTO_INCREMENT,
    consultation_id     BIGINT NOT NULL,
    procedure_id        BIGINT NOT NULL,
    procedure_label     VARCHAR(150) NOT NULL,
    quantity            INT NOT NULL DEFAULT 1,
    applied_price       DECIMAL(12, 2) NOT NULL,
    tooth_or_area       VARCHAR(50),
    remark              VARCHAR(500),
    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_consultation_procedure PRIMARY KEY (id),
    CONSTRAINT fk_consultation_procedure_consultation
        FOREIGN KEY (consultation_id) REFERENCES consultation (id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_consultation_procedure_catalog
        FOREIGN KEY (procedure_id) REFERENCES procedure_catalog (id)
        ON DELETE RESTRICT,
    CONSTRAINT chk_consultation_procedure_quantity CHECK (quantity > 0),
    CONSTRAINT chk_consultation_procedure_price CHECK (applied_price >= 0),
    INDEX idx_consultation_procedure_consultation (consultation_id),
    INDEX idx_consultation_procedure_procedure (procedure_id)
);

CREATE TABLE IF NOT EXISTS invoice (
    id                  BIGINT NOT NULL AUTO_INCREMENT,
    number              VARCHAR(40) NOT NULL,
    consultation_id     BIGINT NOT NULL,
    invoice_date        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total_amount        DECIMAL(12, 2) NOT NULL,
    status              ENUM('DRAFT', 'VALIDATED') NOT NULL DEFAULT 'DRAFT',
    author_id           BIGINT NOT NULL,        -- utilisateur connecté qui a créé la facture
    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    validated_at        DATETIME NULL,
    CONSTRAINT pk_invoice PRIMARY KEY (id),
    CONSTRAINT uk_invoice_number UNIQUE (number),
    CONSTRAINT uk_invoice_consultation UNIQUE (consultation_id),
    CONSTRAINT fk_invoice_consultation
        FOREIGN KEY (consultation_id) REFERENCES consultation (id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_invoice_author
        FOREIGN KEY (author_id) REFERENCES utilisateurs (id_utilisateur)
        ON DELETE RESTRICT,
    CONSTRAINT chk_invoice_total CHECK (total_amount >= 0),
    CONSTRAINT chk_invoice_validation CHECK (
        (status = 'DRAFT' AND validated_at IS NULL) OR
        (status = 'VALIDATED' AND validated_at IS NOT NULL)
    ),
    INDEX idx_invoice_date (invoice_date),
    INDEX idx_invoice_status (status),
    INDEX idx_invoice_status_validated (status, validated_at)
);

CREATE TABLE IF NOT EXISTS invoice_line (
    id                          BIGINT NOT NULL AUTO_INCREMENT,
    invoice_id                  BIGINT NOT NULL,
    consultation_procedure_id   BIGINT NOT NULL,
    label                       VARCHAR(150) NOT NULL,
    quantity                    INT NOT NULL,
    unit_price                  DECIMAL(12, 2) NOT NULL,
    line_amount                 DECIMAL(12, 2) NOT NULL,
    CONSTRAINT pk_invoice_line PRIMARY KEY (id),
    CONSTRAINT uk_invoice_line_procedure UNIQUE (consultation_procedure_id),
    CONSTRAINT fk_invoice_line_invoice
        FOREIGN KEY (invoice_id) REFERENCES invoice (id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_invoice_line_procedure
        FOREIGN KEY (consultation_procedure_id) REFERENCES consultation_procedure (id)
        ON DELETE RESTRICT,
    CONSTRAINT chk_invoice_line_quantity CHECK (quantity > 0),
    CONSTRAINT chk_invoice_line_price CHECK (unit_price >= 0),
    CONSTRAINT chk_invoice_line_amount CHECK (line_amount = quantity * unit_price),
    INDEX idx_invoice_line_invoice (invoice_id)
);
