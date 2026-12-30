USE dentalProAuthDB;

INSERT IGNORE INTO privileges (code, libelle) VALUES ('ANALYTICS_READ', 'Consulter les statistiques du cabinet');
INSERT IGNORE INTO role_privileges (id_role, id_privilege)
SELECT r.id_role, p.id_privilege FROM roles r CROSS JOIN privileges p
WHERE r.type IN ('ADMIN', 'MEDECIN') AND p.code = 'ANALYTICS_READ';
