SET search_path TO streamix_identity;

CREATE TABLE outbox_events (
    id              UUID         NOT NULL DEFAULT gen_random_uuid(),
    event_id        UUID         NOT NULL,
    event_type      VARCHAR(100) NOT NULL,
    aggregate_id    UUID         NOT NULL,
    destination     VARCHAR(20)  NOT NULL,
    destination_ref VARCHAR(255) NOT NULL,
    payload         JSONB        NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    attempt_count   INTEGER      NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    last_attempt_at TIMESTAMPTZ,
    next_attempt_at TIMESTAMPTZ,
    last_error      TEXT,
    published_at    TIMESTAMPTZ,

    CONSTRAINT pk_outbox_events             PRIMARY KEY (id),
    CONSTRAINT uq_outbox_events_event_id    UNIQUE (event_id),
    CONSTRAINT ck_outbox_events_destination CHECK (destination IN ('KAFKA', 'RABBITMQ')),
    CONSTRAINT ck_outbox_events_status      CHECK (status IN ('PENDING', 'PUBLISHED', 'FAILED')),
    CONSTRAINT ck_outbox_events_attempt     CHECK (attempt_count >= 0)
);

-- outbox_events: outbox relay polls by status + next_attempt_at
CREATE INDEX idx_outbox_events_status ON outbox_events (status);

CREATE INDEX idx_outbox_events_pending_next_attempt ON outbox_events (next_attempt_at)
    WHERE status = 'PENDING';

CREATE INDEX idx_outbox_events_aggregate_id ON outbox_events (aggregate_id);
