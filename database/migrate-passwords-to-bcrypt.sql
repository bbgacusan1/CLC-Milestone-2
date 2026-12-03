-- User Story 2: one-time migration of existing accounts to BCrypt.
--
-- pgcrypto's crypt() with gen_salt('bf', 10) produces $2a$10$ hashes, the
-- same format Spring Security's BCryptPasswordEncoder reads and writes.
-- Safe to re-run: rows that already hold a BCrypt hash ($2...) are skipped.
--
-- Run this against the hosted database immediately AFTER Render has
-- deployed the BCrypt version of the application.

CREATE EXTENSION IF NOT EXISTS pgcrypto;

UPDATE users
SET password = crypt(password, gen_salt('bf', 10))
WHERE password NOT LIKE '$2%';

-- Verification without exposing hashes: every row should show $2a$10$ and 60.
SELECT username,
       LEFT(password, 7)  AS hash_prefix,
       LENGTH(password)   AS hash_length
FROM users
ORDER BY username;