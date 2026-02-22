-- V1: Create users table
CREATE TABLE IF NOT EXISTS users (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email            VARCHAR(255) UNIQUE NOT NULL,
    password_hash    VARCHAR(255),
    google_id        VARCHAR(255) UNIQUE,
    full_name        VARCHAR(255) NOT NULL,
    profile_picture  VARCHAR(500),
    auth_provider    VARCHAR(20) NOT NULL DEFAULT 'email',
    is_verified      BOOLEAN DEFAULT false,
    created_at       TIMESTAMPTZ DEFAULT NOW(),
    last_login       TIMESTAMPTZ,
    CONSTRAINT chk_auth_provider CHECK (auth_provider IN ('google', 'email'))
);

CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_google_id ON users(google_id);
