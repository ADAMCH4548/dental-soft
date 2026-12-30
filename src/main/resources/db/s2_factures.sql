USE dentalProAuthDB;

INSERT IGNORE INTO privileges (code, libelle) VALUES
 ('INVOICE_READ', 'Consulter les factures'),
 ('INVOICE_CREATE', 'Créer une facture'),
 ('INVOICE_VALIDATE', 'Valider une facture');
INSERT IGNORE INTO role_privileges (id_role, id_privilege)
SELECT r.id_role, p.id_privilege FROM roles r CROSS JOIN privileges p
WHERE r.type IN ('MEDECIN','SECRETAIRE') AND p.code IN ('INVOICE_READ','INVOICE_CREATE','INVOICE_VALIDATE');
