-- Tables techniques de messagerie, incluses dans chaque service qui parle a Kafka.
-- Version 0.1 (et non 900) : Flyway refuse par defaut une V2 ajoutee apres une V900 deja appliquee.
CREATE TABLE outbox_events (
    id           UUID PRIMARY KEY,
    -- Ordre d'ecriture : now() est identique pour tous les messages d'une meme transaction.
    seq          BIGINT GENERATED ALWAYS AS IDENTITY,
    aggregate_id VARCHAR(64)  NOT NULL,
    topic        VARCHAR(120) NOT NULL,
    type         VARCHAR(120) NOT NULL,
    payload      JSONB        NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    published_at TIMESTAMPTZ
);
CREATE INDEX idx_outbox_unpublished ON outbox_events (seq) WHERE published_at IS NULL;

CREATE TABLE processed_messages (
    message_id   UUID PRIMARY KEY,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
