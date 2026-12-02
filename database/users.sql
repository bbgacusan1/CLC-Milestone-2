-- password stores a BCrypt hash (60 characters, starting with $2).
-- Plain-text passwords are never stored. There are no seed users here: the
-- first administrator is created at startup by AdminBootstrapRunner, which
-- hashes the BOOTSTRAP_ADMIN_PASSWORD environment variable through UserService.
-- Existing plain-text accounts are converted by migrate-passwords-to-bcrypt.sql.
CREATE TABLE IF NOT EXISTS users (
    user_id                        BIGSERIAL PRIMARY KEY,
    username                  VARCHAR(50)  NOT NULL UNIQUE,
    password                  VARCHAR(100) NOT NULL,
    role                      VARCHAR(20)  NOT NULL DEFAULT 'USER'
                              CHECK (role IN ('USER', 'ADMIN')),
    enabled                   BOOLEAN      NOT NULL DEFAULT TRUE,
    password_change_required  BOOLEAN      NOT NULL DEFAULT FALSE
);