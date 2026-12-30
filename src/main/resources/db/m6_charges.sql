-- Migration additive M6 : à exécuter après le schéma existant.
CREATE TABLE IF NOT EXISTS charges (
    id_charge BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    titre VARCHAR(150) NOT NULL,
    date_charge DATE NOT NULL,
    montant DECIMAL(12,2) NOT NULL,
    description TEXT NULL,
    auteur_id BIGINT NOT NULL,
    CONSTRAINT chk_charge_positive CHECK (montant > 0),
    CONSTRAINT fk_charge_auteur FOREIGN KEY (auteur_id) REFERENCES utilisateurs(id_utilisateur),
    INDEX idx_charge_date (date_charge)
);
