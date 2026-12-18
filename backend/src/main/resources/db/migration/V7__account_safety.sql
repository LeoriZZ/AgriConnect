ALTER TABLE users ADD COLUMN email_verified_at timestamptz;
CREATE TABLE account_links (
    user_id bigint NOT NULL REFERENCES users ON DELETE CASCADE,
    purpose text NOT NULL CHECK (purpose IN ('verify','reset')),
    digest bytea NOT NULL UNIQUE CHECK (octet_length(digest)=32),
    expires_at timestamptz NOT NULL,
    PRIMARY KEY(user_id,purpose)
);
CREATE TABLE admin_factors (
    user_id bigint PRIMARY KEY REFERENCES users ON DELETE CASCADE,
    encrypted_seed bytea NOT NULL,
    last_step bigint NOT NULL
);
CREATE TABLE recovery_codes (
    user_id bigint NOT NULL REFERENCES admin_factors ON DELETE CASCADE,
    digest bytea NOT NULL CHECK (octet_length(digest)=32),
    PRIMARY KEY(user_id,digest)
);
