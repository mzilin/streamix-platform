SET search_path TO streamix_account;

CREATE TABLE users (
    id                   UUID         NOT NULL DEFAULT gen_random_uuid(),
    registration_id      UUID         NOT NULL,
    encrypted_first_name TEXT         NOT NULL,
    encrypted_last_name  TEXT         NOT NULL,
    encrypted_email      TEXT         NOT NULL,
    email_hash           VARCHAR(64)  NOT NULL,
    country              VARCHAR(100) NOT NULL,
    is_email_verified    BOOLEAN      NOT NULL DEFAULT FALSE,
    status               VARCHAR(20)  NOT NULL,
    roles                VARCHAR(100) NOT NULL,
    version              BIGINT       NOT NULL DEFAULT 0,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_email_hash UNIQUE (email_hash),
    CONSTRAINT uq_users_registration_id UNIQUE (registration_id),
    CONSTRAINT ck_users_status CHECK (status IN ('PENDING', 'ACTIVE', 'INACTIVE', 'LOCKED', 'SUSPENDED'))
);

CREATE TABLE addresses (
    id                 UUID         NOT NULL DEFAULT gen_random_uuid(),
    user_id            UUID         NOT NULL,
    address_type       VARCHAR(20)  NOT NULL,
    encrypted_street_1 TEXT         NOT NULL,
    encrypted_street_2 TEXT,
    encrypted_city     TEXT         NOT NULL,
    county             VARCHAR(255),
    country            VARCHAR(100) NOT NULL,
    encrypted_postcode TEXT         NOT NULL,
    version            BIGINT       NOT NULL DEFAULT 0,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_addresses              PRIMARY KEY (id),
    CONSTRAINT fk_addresses_user_id      FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_addresses_address_type CHECK (address_type IN ('BILLING', 'SHIPPING'))
);

CREATE TABLE passwords (
    id                UUID         NOT NULL DEFAULT gen_random_uuid(),
    user_id           UUID         NOT NULL,
    password_hash     VARCHAR(255) NOT NULL,
    incorrect_entries INTEGER      NOT NULL DEFAULT 0,
    locked_until      TIMESTAMPTZ,
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    version           BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT pk_passwords                   PRIMARY KEY (id),
    CONSTRAINT fk_passwords_user_id           FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_passwords_user_id           UNIQUE (user_id),
    CONSTRAINT ck_passwords_incorrect_entries CHECK (incorrect_entries >= 0),
    CONSTRAINT ck_passwords_version           CHECK (version >= 0)
);

CREATE TABLE verification_tokens (
    id                   UUID         NOT NULL DEFAULT gen_random_uuid(),
    user_id              UUID         NOT NULL,
    token_hash           VARCHAR(64)  NOT NULL,
    encrypted_first_name VARCHAR(255) NOT NULL,
    encrypted_email      VARCHAR(255) NOT NULL,
    expires_at           TIMESTAMPTZ  NOT NULL,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_verification_tokens            PRIMARY KEY (id),
    CONSTRAINT fk_verification_tokens_user_id    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_verification_tokens_user_id    UNIQUE (user_id),
    CONSTRAINT uq_verification_tokens_token_hash UNIQUE (token_hash)
);

CREATE TABLE reset_tokens (
    id          UUID        NOT NULL DEFAULT gen_random_uuid(),
    user_id     UUID        NOT NULL,
    token_hash  VARCHAR(64) NOT NULL,
    expiry_date TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_reset_tokens            PRIMARY KEY (id),
    CONSTRAINT fk_reset_tokens_user_id    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_reset_tokens_user_id    UNIQUE (user_id),
    CONSTRAINT uq_reset_tokens_token_hash UNIQUE (token_hash)
);
