CREATE TABLE guest_session (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    token_hash BYTEA NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT guest_session_token_hash_unique UNIQUE (token_hash),
    CONSTRAINT guest_session_token_hash_length CHECK (octet_length(token_hash) = 32),
    CONSTRAINT guest_session_valid_period CHECK (
        isfinite(created_at) AND isfinite(expires_at) AND expires_at > created_at
    )
);
