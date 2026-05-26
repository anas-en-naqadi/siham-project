-- Allows agent-created KYC client records that cannot log in.
-- Required for POST /api/transferts/avec-nouveau-client on existing MySQL schemas.

ALTER TABLE utilisateurs
  MODIFY email VARCHAR(255) NULL,
  MODIFY motDePasseHash VARCHAR(255) NULL;
