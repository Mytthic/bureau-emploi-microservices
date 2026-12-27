-- =====================================================================
--  MS4 - Transactional outbox (MS4 document, section 12)
--  An event is written HERE in the same transaction as the business change.
--  OutboxPublisher then sends it to RabbitMQ: if RabbitMQ is down, the row
--  waits and is sent later, so no event is lost.
-- =====================================================================

CREATE TABLE outbox_events (
    id            UUID           PRIMARY KEY,
    aggregate_id  UUID           NOT NULL,        -- the enrollment or certificate concerned
    event_type    VARCHAR(50)    NOT NULL,        -- e.g. CertificateIssued
    routing_key   VARCHAR(100)   NOT NULL,        -- e.g. certificate.issued
    payload       VARCHAR(4000)  NOT NULL,        -- the event as JSON
    created_at    TIMESTAMP      NOT NULL,
    published_at  TIMESTAMP,                      -- NULL = not sent yet
    attempts      INTEGER        NOT NULL
);
CREATE INDEX idx_outbox_unpublished ON outbox_events (published_at, created_at);
