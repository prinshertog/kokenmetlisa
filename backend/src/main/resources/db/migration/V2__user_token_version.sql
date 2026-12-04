-- Versie per gebruiker om JWT's server-side te kunnen intrekken (logout, wachtwoordwijziging).
ALTER TABLE users ADD COLUMN token_version INTEGER NOT NULL DEFAULT 0;
