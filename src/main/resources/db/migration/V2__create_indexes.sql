SET search_path TO streamix_account;

CREATE UNIQUE INDEX uq_addresses_user_type
    ON streamix_account.addresses (user_id, address_type);

CREATE INDEX idx_users_status ON users (status);

CREATE INDEX idx_addresses_user_id ON addresses (user_id);
