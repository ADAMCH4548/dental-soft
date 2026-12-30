USE dentalProAuthDB;

CREATE TABLE IF NOT EXISTS procedure_catalog (
    id                  BIGINT NOT NULL AUTO_INCREMENT,
    label               VARCHAR(150) NOT NULL,
    description         VARCHAR(500),
    reference_price     DECIMAL(12, 2) NOT NULL,
    active              BOOLEAN NOT NULL DEFAULT TRUE,
    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
                        ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_procedure_catalog PRIMARY KEY (id),
    CONSTRAINT uk_procedure_catalog_label UNIQUE (label),
    CONSTRAINT chk_procedure_catalog_price CHECK (reference_price >= 0),
    CONSTRAINT chk_procedure_catalog_label CHECK (CHAR_LENGTH(TRIM(label)) > 0)
);
INSERT IGNORE INTO procedure_catalog (id, label, description, reference_price)
VALUES
    (1, 'Consultation', 'Consultation et examen clinique', 200.00),
    (2, 'Détartrage', 'Détartrage et polissage', 400.00),
    (3, 'Obturation', 'Obturation composite d''une dent', 350.00),
    (4, 'Extraction simple', 'Extraction d''une dent', 300.00),
    (5, 'Dévitalisation', 'Traitement endodontique d''une dent', 900.00);

INSERT IGNORE INTO privileges (code, libelle) VALUES ('CATALOG_MANAGE', 'Gérer le catalogue des actes');
INSERT IGNORE INTO role_privileges (id_role, id_privilege)
SELECT r.id_role, p.id_privilege FROM roles r CROSS JOIN privileges p
WHERE r.type = 'MEDECIN' AND p.code = 'CATALOG_MANAGE';
