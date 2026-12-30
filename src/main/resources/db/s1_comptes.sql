-- Mise à niveau non destructive des bases créées avec le socle initial.
USE dentalProAuthDB;
START TRANSACTION;
INSERT IGNORE INTO privileges (code, libelle)
VALUES ('USER_MANAGE', 'Gérer les comptes du personnel');
INSERT IGNORE INTO role_privileges (id_role, id_privilege)
SELECT r.id_role, p.id_privilege FROM roles r CROSS JOIN privileges p
WHERE r.type = 'ADMIN' AND p.code = 'USER_MANAGE';
INSERT IGNORE INTO privileges (code, libelle)
VALUES ('PATIENT_DELETE', 'Supprimer une fiche patient');
INSERT IGNORE INTO role_privileges (id_role, id_privilege)
SELECT r.id_role, p.id_privilege FROM roles r CROSS JOIN privileges p
WHERE r.type IN ('MEDECIN', 'SECRETAIRE') AND p.code = 'PATIENT_DELETE';
DELETE rp FROM role_privileges rp
JOIN roles r ON r.id_role = rp.id_role
JOIN privileges p ON p.id_privilege = rp.id_privilege
WHERE r.type = 'ADMIN' AND (LEFT(p.code, 8) = 'PATIENT_' OR LEFT(p.code, 8) = 'MEDICAL_');
COMMIT;
