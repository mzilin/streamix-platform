SET search_path TO streamix_identity;

-- Passcodes: expiry-based cleanup
CREATE INDEX idx_passcodes_expiry_date ON passcodes (expiry_date);

-- Passcodes: locked accounts
CREATE INDEX idx_passcodes_locked_until ON passcodes (locked_until)
    WHERE locked_until IS NOT NULL;

-- Passwords: locked accounts
CREATE INDEX idx_passwords_locked_until ON passwords (locked_until)
    WHERE locked_until IS NOT NULL;

-- identity_outbox_events: outbox relay polls by status + next_attempt_at
CREATE INDEX idx_identity_outbox_events_status ON identity_outbox_events (status);

CREATE INDEX idx_identity_outbox_events_pending_next_attempt
    ON identity_outbox_events (next_attempt_at)
    WHERE status = 'PENDING';

CREATE INDEX idx_identity_outbox_events_aggregate_id ON identity_outbox_events (aggregate_id);

-- registration_operations: lookup by email; TTL-based cleanup by expires_at
CREATE INDEX idx_registration_operations_email ON registration_operations (email);

CREATE INDEX idx_registration_operations_state ON registration_operations (state);

CREATE INDEX idx_registration_operations_expires_at ON registration_operations (expires_at);

-- reset_tokens: lookup by user_id; TTL-based cleanup by expiry_date
CREATE INDEX idx_reset_tokens_user_id ON reset_tokens (user_id);

CREATE INDEX idx_reset_tokens_expiry_date ON reset_tokens (expiry_date);

-- verification_tokens: TTL-based cleanup by expires_at
CREATE INDEX idx_verification_tokens_expires_at ON verification_tokens (expires_at);
