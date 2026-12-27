-- =====================================================================
--  MS3 - V5
--  1. The candidate sends their CV as a PDF. MS3 keeps it as the frozen version of the submitted CV
--     (one file per application). TODO MS1: when candidate-service stores CVs, point to its versions.
--  2. Interviews: on-site location, reschedule requested by the candidate, who cancelled.
-- =====================================================================
ALTER TABLE applications ADD COLUMN cv_file_name VARCHAR(255);

CREATE TABLE application_cvs (
    id             UUID          PRIMARY KEY,   -- = applications.cv_id
    application_id UUID          NOT NULL,
    file_name      VARCHAR(255)  NOT NULL,
    content_type   VARCHAR(100)  NOT NULL,
    size_bytes     BIGINT        NOT NULL,
    sha256         VARCHAR(64)   NOT NULL,      -- fingerprint of the file: proves which version was sent
    data           BYTEA         NOT NULL,
    uploaded_at    TIMESTAMP     NOT NULL,
    CONSTRAINT uk_cv_application UNIQUE (application_id),
    CONSTRAINT fk_cv_application FOREIGN KEY (application_id) REFERENCES applications (id)
);

ALTER TABLE interviews ADD COLUMN location VARCHAR(300);          -- on-site interview: where
ALTER TABLE interviews ADD COLUMN reschedule_reason VARCHAR(1000); -- candidate asked for another date: why
ALTER TABLE interviews ADD COLUMN proposed_at TIMESTAMP;           -- ...and which date they propose
ALTER TABLE interviews ADD COLUMN cancelled_by VARCHAR(20);        -- CANDIDATE or RECRUITER
