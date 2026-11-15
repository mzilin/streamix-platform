SET search_path TO streamix_identity;

CREATE INDEX idx_registrations_email_hash ON registrations (email_hash);

CREATE INDEX idx_registrations_state ON registrations (state);

CREATE INDEX idx_registrations_expires_at ON registrations (expires_at);

CREATE INDEX idx_passwords_locked_until ON passwords (locked_until)
    WHERE locked_until IS NOT NULL;

CREATE INDEX idx_reset_tokens_user_id ON reset_tokens (user_id);

CREATE INDEX idx_reset_tokens_expiry_date ON reset_tokens (expiry_date);

CREATE INDEX idx_verification_tokens_expires_at ON verification_tokens (expires_at);
