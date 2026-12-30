-- The certificates earned with training-service (MS4), copied from the event "certificate.issued".
-- id = the id of the certificate in MS4: the same event received twice changes nothing.
CREATE TABLE certificate (
    id                 UUID PRIMARY KEY,
    candidate_id       UUID         NOT NULL REFERENCES candidate (id) ON DELETE CASCADE,
    training_title     VARCHAR(150) NOT NULL,
    issue_date         DATE         NOT NULL,
    verification_code  VARCHAR(30)  NOT NULL
);
CREATE INDEX idx_certificate_candidate ON certificate (candidate_id);
