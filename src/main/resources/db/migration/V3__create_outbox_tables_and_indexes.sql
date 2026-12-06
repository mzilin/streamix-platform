SET search_path TO streamix_identity;

CREATE TABLE outbox_events (
    id              UUID         NOT NULL DEFAULT gen_random_uuid(),
    aggregate_id    UUID         NOT NULL,
    event_type      VARCHAR(150) NOT NULL,
    destination     VARCHAR(20)  NOT NULL,
    topic           VARCHAR(255),
    routing_key     VARCHAR(255),
    exchange_name   VARCHAR(255),
    payload_bytes   BYTEA,
    payload_json    JSONB,
    schema_id       INTEGER,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    published_at    TIMESTAMPTZ,
    attempts        INTEGER      NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ,
    failed_at       TIMESTAMPTZ,
    last_error      TEXT,
    claimed_by      VARCHAR(255),
    claimed_at      TIMESTAMPTZ,
    claim_token     UUID,

    CONSTRAINT pk_outbox_events PRIMARY KEY (id),
    CONSTRAINT ck_outbox_events_destination CHECK (destination IN ('KAFKA', 'RABBITMQ')),
    CONSTRAINT ck_outbox_events_attempts CHECK (attempts >= 0),
    CONSTRAINT ck_outbox_events_publication_state CHECK (published_at IS NULL OR failed_at IS NULL)
);

CREATE INDEX idx_outbox_events_pending
    ON outbox_events (next_attempt_at, created_at)
    WHERE published_at IS NULL AND failed_at IS NULL;

CREATE INDEX idx_outbox_events_aggregate_id ON outbox_events (aggregate_id);

CREATE INDEX idx_outbox_events_claimed_at ON outbox_events (claimed_at) WHERE claimed_at IS NOT NULL;
