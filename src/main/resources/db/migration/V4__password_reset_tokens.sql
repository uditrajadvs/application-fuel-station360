ALTER TABLE users ADD COLUMN credential_version bigint NOT NULL DEFAULT 0;

CREATE TABLE password_reset_tokens (
    user_id bigint PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    token_hash varchar(64) NOT NULL UNIQUE,
    expires_at timestamptz NOT NULL
);
