SET search_path TO streamix_account;

CREATE UNIQUE INDEX uq_addresses_user_type
    ON streamix_account.addresses (user_id, address_type);

CREATE INDEX idx_users_status ON users (status);

CREATE INDEX idx_addresses_user_id ON addresses (user_id);

CREATE INDEX idx_passwords_locked_until ON passwords (locked_until)
    WHERE locked_until IS NOT NULL;

CREATE INDEX idx_verification_tokens_expires_at ON verification_tokens (expires_at);

CREATE INDEX idx_reset_tokens_expiry_date ON reset_tokens (expiry_date);
