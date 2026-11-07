SET search_path TO streamix_identity;

-- registrations: lookup by email; TTL-based cleanup by expires_at
CREATE INDEX idx_registrations_email ON registrations (email);

CREATE INDEX idx_registrations_state ON registrations (state);

CREATE INDEX idx_registrations_expires_at ON registrations (expires_at);

-- Passwords: locked accounts
CREATE INDEX idx_passwords_locked_until ON passwords (locked_until)
    WHERE locked_until IS NOT NULL;

-- Passcodes: expiry-based cleanup
CREATE INDEX idx_passcodes_expiry_date ON passcodes (expiry_date);

-- Passcodes: locked accounts
CREATE INDEX idx_passcodes_locked_until ON passcodes (locked_until)
    WHERE locked_until IS NOT NULL;

-- reset_tokens: lookup by user_id; TTL-based cleanup by expiry_date
CREATE INDEX idx_reset_tokens_user_id ON reset_tokens (user_id);

CREATE INDEX idx_reset_tokens_expiry_date ON reset_tokens (expiry_date);

-- verification_tokens: TTL-based cleanup by expires_at
CREATE INDEX idx_verification_tokens_expires_at ON verification_tokens (expires_at);
