SET search_path TO streamix_account;

-- users: status-based queries (e.g. find all LOCKED/SUSPENDED users)
CREATE INDEX idx_users_status ON users (status);

-- addresses: user-scoped lookups
CREATE INDEX idx_addresses_user_id ON addresses (user_id);
