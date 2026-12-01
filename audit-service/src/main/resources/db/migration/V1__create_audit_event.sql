CREATE TABLE audit_event (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id          UUID NOT NULL,
    schema_version    INT NOT NULL,
    occurred_at       TIMESTAMPTZ NOT NULL,
    received_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    service_name      TEXT NOT NULL,
    event_type        TEXT NOT NULL,
    actor_user_id     TEXT,
    subject_type      TEXT,
    subject_id        TEXT,
    CONSTRAINT uq_audit_event_event_id UNIQUE (event_id)
);

CREATE INDEX idx_audit_event_occurred_at      ON audit_event (occurred_at DESC);
CREATE INDEX idx_audit_event_service_occurred ON audit_event (service_name, occurred_at DESC);
CREATE INDEX idx_audit_event_type_occurred    ON audit_event (event_type, occurred_at DESC);
CREATE INDEX idx_audit_event_actor_occurred   ON audit_event (actor_user_id, occurred_at DESC);
CREATE INDEX idx_audit_event_received_at      ON audit_event (received_at);
