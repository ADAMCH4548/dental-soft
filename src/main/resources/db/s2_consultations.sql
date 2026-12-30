USE dentalProAuthDB;

INSERT IGNORE INTO privileges (code, libelle) VALUES
 ('CONSULTATION_READ', 'Consulter les visites'),
 ('CONSULTATION_MANAGE', 'Gérer les consultations');
INSERT IGNORE INTO role_privileges (id_role, id_privilege)
SELECT r.id_role, p.id_privilege FROM roles r CROSS JOIN privileges p
WHERE (r.type IN ('MEDECIN','SECRETAIRE') AND p.code = 'CONSULTATION_READ')
   OR (r.type = 'MEDECIN' AND p.code = 'CONSULTATION_MANAGE');
