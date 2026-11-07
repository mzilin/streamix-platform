SET search_path TO streamix_account;

CREATE TABLE users (
    id                UUID         NOT NULL DEFAULT gen_random_uuid(),
    registration_id   UUID         NOT NULL,
    first_name        VARCHAR(100) NOT NULL,
    last_name         VARCHAR(100) NOT NULL,
    email             VARCHAR(255) NOT NULL,
    country           VARCHAR(100) NOT NULL,
    is_email_verified BOOLEAN      NOT NULL DEFAULT FALSE,
    status            VARCHAR(20)  NOT NULL,
    roles             VARCHAR(100) NOT NULL DEFAULT 'USER',
    version           BIGINT       NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT uq_users_registration_id UNIQUE (registration_id),
    CONSTRAINT ck_users_status CHECK (status IN ('PENDING', 'ACTIVE', 'INACTIVE', 'LOCKED', 'SUSPENDED'))
);

CREATE TABLE addresses (
    id           UUID         NOT NULL DEFAULT gen_random_uuid(),
    user_id      UUID         NOT NULL,
    address_type VARCHAR(20)  NOT NULL,
    street_1     VARCHAR(255) NOT NULL,
    street_2     VARCHAR(255),
    city         VARCHAR(255) NOT NULL,
    county       VARCHAR(255),
    country      VARCHAR(100) NOT NULL,
    postcode     VARCHAR(20)  NOT NULL,
    version      BIGINT       NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_addresses              PRIMARY KEY (id),
    CONSTRAINT fk_addresses_user_id      FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_addresses_address_type CHECK (address_type IN ('BILLING', 'SHIPPING'))
);
