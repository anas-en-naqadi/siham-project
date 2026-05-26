-- Clean up existing data to prevent duplicate key or constraint errors on multiple runs
SET FOREIGN_KEY_CHECKS = 0;

-- 1. Level 4 (Child-most tables referencing transferts)
DELETE FROM declarations_soupcon;
DELETE FROM transferts_mobile_money;

-- 2. Level 3 (Tables referencing clients / pieces_identite / agents / corridors / transferts)
DELETE FROM transferts;
DELETE FROM expediteurs;
DELETE FROM pieces_identite;
DELETE FROM caisse_operations;
DELETE FROM clotures_caisse;
DELETE FROM journal_audit;
DELETE FROM notifications;
DELETE FROM historique_taux;

-- 3. Level 2 (Joined inheritance sub-tables of utilisateurs)
DELETE FROM agents;
DELETE FROM clients;
DELETE FROM managers;
DELETE FROM administrateurs;

-- 4. Level 1 (Parent lookup tables and base tables)
DELETE FROM utilisateurs;
DELETE FROM grilles_tarifaires;
DELETE FROM corridors;
DELETE FROM agences;
DELETE FROM devises;
DELETE FROM beneficiaires;
DELETE FROM liste_ofac;
DELETE FROM regles_aml;

SET FOREIGN_KEY_CHECKS = 1;

-- 1. Insert Devises (Currencies)
-- columns: id, code, nom, symbole, active, tauxVersEuro, derniereMaj, sourceTaux
INSERT INTO devises (id, code, nom, symbole, active, tauxVersEuro, derniereMaj, sourceTaux) VALUES
(1, 'EUR', 'Euro', '€', 1, 1.000000, NOW(), 'MANUEL'),
(2, 'MAD', 'Dirham Marocain', 'DH', 1, 0.092000, NOW(), 'MANUEL'),
(3, 'XOF', 'Franc CFA', 'CFA', 1, 0.001524, NOW(), 'MANUEL'),
(4, 'USD', 'Dollar Américain', '$', 1, 0.925000, NOW(), 'MANUEL');

-- 2. Insert Agences
-- columns: id, nom, adresse, pays, plafondJournalier, montantTraiteAujourdhui, active
INSERT INTO agences (id, nom, adresse, pays, plafondJournalier, montantTraiteAujourdhui, active) VALUES
(1, 'Agence Casablanca Centre', 'Boulevard Anfa, Casablanca', 'MA', 500000.00, 0.00, 1),
(2, 'Agence Paris Belleville', 'Rue de Belleville, Paris', 'FR', 1000000.00, 0.00, 1),
(3, 'Agence Dakar Plateau', 'Avenue Pompidou, Dakar', 'SN', 300000.00, 0.00, 1);

-- 3. Insert Utilisateurs (Inheritance: JOINED)
-- Columns: id, dtype, nom, prenom, email, motDePasseHash, telephone, pays, role, actif, creeLe
-- NB: The motDePasseHash is the BCrypt hash for "Okane123"

-- Administrator
INSERT INTO utilisateurs (id, dtype, nom, prenom, email, motDePasseHash, telephone, pays, role, actif, creeLe) VALUES
(1, 'ADMIN', 'Okane', 'Admin', 'okane.admin@gmail.com', '$2a$12$a8xYl/c8hJkR8qNleU2KeeZ.UuB6iXh1Nlh1yUf7hCpl.Lz5D.r3K', '+212600000000', 'MA', 'ROLE_ADMIN', 1, NOW());

-- Agents
INSERT INTO utilisateurs (id, dtype, nom, prenom, email, motDePasseHash, telephone, pays, role, actif, creeLe) VALUES
(2, 'AGENT', 'Test', 'Agent', 'agent.test@okanetransfer.com', '$2a$12$a8xYl/c8hJkR8qNleU2KeeZ.UuB6iXh1Nlh1yUf7hCpl.Lz5D.r3K', '+212611111111', 'MA', 'ROLE_AGENT', 1, NOW()),
(3, 'AGENT', 'Martin', 'Sophie', 'sophie.martin@okanetransfer.com', '$2a$12$a8xYl/c8hJkR8qNleU2KeeZ.UuB6iXh1Nlh1yUf7hCpl.Lz5D.r3K', '+33622222222', 'FR', 'ROLE_AGENT', 1, NOW());

-- Clients
INSERT INTO utilisateurs (id, dtype, nom, prenom, email, motDePasseHash, telephone, pays, role, actif, creeLe) VALUES
(4, 'CLIENT', 'Dupont', 'Jean', 'dupont.test@gmail.com', '$2a$12$a8xYl/c8hJkR8qNleU2KeeZ.UuB6iXh1Nlh1yUf7hCpl.Lz5D.r3K', '+33644444444', 'FR', 'ROLE_CLIENT', 1, NOW()),
(5, 'CLIENT', 'Alami', 'Fatima', 'alami.test@gmail.com', '$2a$12$a8xYl/c8hJkR8qNleU2KeeZ.UuB6iXh1Nlh1yUf7hCpl.Lz5D.r3K', '+212655555555', 'MA', 'ROLE_CLIENT', 1, NOW()),
(6, 'CLIENT', 'Diop', 'Amadou', 'diop.test@gmail.com', '$2a$12$a8xYl/c8hJkR8qNleU2KeeZ.UuB6iXh1Nlh1yUf7hCpl.Lz5D.r3K', '+221776666666', 'SN', 'ROLE_CLIENT', 1, NOW());

-- 4. Insert Agents details (Foreign key to utilisateurs(id))
-- columns: id, agence_id, soldeCaisse
INSERT INTO agents (id, agence_id, soldeCaisse) VALUES
(2, 1, 25000.00), -- Agent Test works at Casablanca Centre
(3, 2, 15000.00); -- Sophie Martin works at Paris Belleville

-- 5. Insert Clients details (Foreign key to utilisateurs(id))
-- columns: id, twoFactorActive
INSERT INTO clients (id, twoFactorActive) VALUES
(4, 0),
(5, 0),
(6, 0);

-- 6. Insert Pieces d'identité (Foreign key to clients(id))
-- TypePiece: CIN, PASSEPORT, CARTE_SEJOUR, PERMIS
-- The 'numero' values are AES-256 encrypted using secret key "12345678901234567890123456789012" and IV "1234567890123456"
-- so they decrypt correctly without runtime security filter exceptions:
-- 'QP39JGigG16o0qifhml7nA==' -> 'AB123456'
-- 'xrV4aQdb3NTSFjvpg+L8Qw==' -> 'CD789012'
-- 'qvxq78asvkIGniw6NX7IeQ==' -> 'EF345678'
INSERT INTO pieces_identite (id, numero, type, paysEmetteur, dateExpiration, principale, client_id) VALUES
(1, 'QP39JGigG16o0qifhml7nA==', 'CIN', 'FR', '2030-12-31', 1, 4), -- Dupont (CIN: AB123456)
(2, 'xrV4aQdb3NTSFjvpg+L8Qw==', 'CIN', 'MA', '2031-06-30', 1, 5), -- Alami (CIN: CD789012)
(3, 'qvxq78asvkIGniw6NX7IeQ==', 'PASSEPORT', 'SN', '2029-05-15', 1, 6); -- Diop (PASSEPORT: EF345678)

-- 7. Insert Corridors
-- columns: id, devise_source_id, devise_destination_id, actif, dateActivation
INSERT INTO corridors (id, devise_source_id, devise_destination_id, actif, dateActivation) VALUES
(1, 1, 2, 1, '2026-01-01'), -- EUR to MAD (France to Morocco)
(2, 2, 3, 1, '2026-01-01'), -- MAD to XOF (Morocco to Senegal)
(3, 1, 3, 1, '2026-01-01'), -- EUR to XOF (France to Senegal)
(4, 2, 2, 1, '2026-01-01'); -- MAD to MAD (Local Morocco)

-- 8. Insert Grilles Tarifaires (Transaction ranges and agency commissions)
-- columns: id, corridor_id, montantMin, montantMax, fraisFixe, fraisPourcentage, partAgence, partCentrale
INSERT INTO grilles_tarifaires (id, corridor_id, montantMin, montantMax, fraisFixe, fraisPourcentage, partAgence, partCentrale) VALUES
-- EUR to MAD
(1, 1, 0.00, 100.00, 5.00, 1.00, 2.00, 3.00),
(2, 1, 100.01, 500.00, 10.00, 1.50, 4.00, 6.00),
(3, 1, 500.01, 10000.00, 20.00, 2.00, 8.00, 12.00),

-- MAD to XOF
(4, 2, 0.00, 1000.00, 15.00, 1.00, 6.00, 9.00),
(5, 2, 1000.01, 50000.00, 50.00, 1.50, 20.00, 30.00),

-- EUR to XOF
(6, 3, 0.00, 100.00, 4.00, 1.00, 1.50, 2.50),
(7, 3, 100.01, 500.00, 8.00, 1.20, 3.00, 5.00),
(8, 3, 500.01, 10000.00, 15.00, 1.80, 6.00, 9.00),

-- MAD to MAD
(9, 4, 0.00, 500.00, 10.00, 0.50, 4.00, 6.00),
(10, 4, 500.01, 20000.00, 25.00, 1.00, 10.00, 15.00);
