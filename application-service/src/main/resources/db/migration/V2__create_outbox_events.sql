-- =====================================================================
--  MS3 - Transactional outbox (MS3 document, section 12)
--
--  When an application changes status, an event row is written HERE, in the SAME
--  transaction as the status change. A background task (OutboxPublisher) then sends
--  the unpublished rows to RabbitMQ. So an event is never lost: if RabbitMQ is down,
--  the row stays unpublished and is sent later.
-- =====================================================================

CREATE TABLE outbox_events (
    id            UUID           PRIMARY KEY,
    aggregate_id  UUID           NOT NULL,        -- the application concerned
    event_type    VARCHAR(50)    NOT NULL,        -- e.g. ApplicationAccepted
    routing_key   VARCHAR(100)   NOT NULL,        -- e.g. application.accepted
    payload       VARCHAR(4000)  NOT NULL,        -- the event as JSON
    created_at    TIMESTAMP      NOT NULL,
    published_at  TIMESTAMP,                      -- NULL = not sent to RabbitMQ yet
    attempts      INTEGER        NOT NULL DEFAULT 0
);
CREATE INDEX idx_outbox_unpublished ON outbox_events (published_at, created_at);
