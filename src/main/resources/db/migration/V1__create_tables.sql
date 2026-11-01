SET search_path TO streamix_identity;

CREATE TABLE passcodes (
    id                UUID         NOT NULL DEFAULT gen_random_uuid(),
    user_id           UUID         NOT NULL,
    passcode_hash     VARCHAR(64)  NOT NULL,
    pepper_version    SMALLINT     NOT NULL DEFAULT 1,
    expiry_date       TIMESTAMPTZ  NOT NULL,
    incorrect_entries INTEGER      NOT NULL DEFAULT 0,
    locked_until      TIMESTAMPTZ,
    last_updated      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    version           BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT pk_passcodes PRIMARY KEY (id),
    CONSTRAINT uq_passcodes_user_id UNIQUE (user_id),
    CONSTRAINT ck_passcodes_incorrect CHECK (incorrect_entries >= 0),
    CONSTRAINT ck_passcodes_version CHECK (version >= 0),
    CONSTRAINT ck_passcodes_pepper_version CHECK (pepper_version > 0)
);

CREATE TABLE passwords (
    id                UUID         NOT NULL DEFAULT gen_random_uuid(),
    user_id           UUID         NOT NULL,
    password_hash     VARCHAR(255) NOT NULL,
    incorrect_entries INTEGER      NOT NULL DEFAULT 0,
    locked_until      TIMESTAMPTZ,
    last_updated      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    version           BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT pk_passwords PRIMARY KEY (id),
    CONSTRAINT uq_passwords_user_id UNIQUE (user_id),
    CONSTRAINT ck_passwords_incorrect CHECK (incorrect_entries >= 0),
    CONSTRAINT ck_passwords_version CHECK (version >= 0)
);

CREATE TABLE registration_operations (
    id              UUID         NOT NULL DEFAULT gen_random_uuid(),
    registration_id UUID         NOT NULL,
    email           VARCHAR(255) NOT NULL,
    state           VARCHAR(50)  NOT NULL DEFAULT 'INITIATED',
    user_id         UUID,
    attempt_count   INTEGER      NOT NULL DEFAULT 1,
    last_error      TEXT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    expires_at      TIMESTAMPTZ  NOT NULL,

    CONSTRAINT pk_registration_operations                PRIMARY KEY (id),
    CONSTRAINT uq_registration_operations_reg_id         UNIQUE (registration_id),
    CONSTRAINT ck_registration_operations_state          CHECK (state IN (
        'INITIATED',
        'VERIFICATION_PENDING',
        'DUPLICATE_IGNORED',
        'FAILED_REQUIRES_RECONCILIATION'
    )),
    CONSTRAINT ck_registration_operations_attempt_count  CHECK (attempt_count >= 1)
);

CREATE TABLE reset_tokens (
    id          UUID        NOT NULL DEFAULT gen_random_uuid(),
    user_id     UUID        NOT NULL,
    token       TEXT        NOT NULL,
    expiry_date TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_reset_tokens PRIMARY KEY (id)
);

CREATE TABLE verification_tokens (
    id         UUID         NOT NULL DEFAULT gen_random_uuid(),
    user_id    UUID         NOT NULL,
    token_hash VARCHAR(64)  NOT NULL,
    first_name VARCHAR(255) NOT NULL,
    email      VARCHAR(255) NOT NULL,
    expires_at TIMESTAMPTZ  NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_verification_tokens         PRIMARY KEY (id),
    CONSTRAINT uq_verification_tokens_user_id UNIQUE (user_id)
);
