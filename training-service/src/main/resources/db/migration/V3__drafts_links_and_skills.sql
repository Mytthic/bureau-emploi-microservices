-- =====================================================================
--  MS4 - drafts, refusal with a reason, private meeting link, skills taught,
--  blocked accounts.
-- =====================================================================

-- DRAFT = the trainer is still writing. SUBMITTED = waits for the admin (this was DRAFT before).
ALTER TABLE training DROP CONSTRAINT ck_training_status;
UPDATE training SET status = 'SUBMITTED' WHERE status = 'DRAFT';
ALTER TABLE training ADD CONSTRAINT ck_training_status
    CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'PUBLISHED', 'ARCHIVED'));

ALTER TABLE training ADD COLUMN rejection_reason VARCHAR(500);                       -- why the admin refused it
ALTER TABLE training ADD COLUMN already_published BOOLEAN DEFAULT FALSE NOT NULL;    -- goes back online once approved
UPDATE training SET already_published = TRUE WHERE status = 'PUBLISHED';

-- One name for the same category (see TrainingService)
UPDATE training SET category = 'Information Technology' WHERE lower(category) IN ('it', 'informatique');

-- What the candidate learns: compared with the skills asked by the job offers
CREATE TABLE training_skill (
    training_id  UUID          NOT NULL REFERENCES training (id) ON DELETE CASCADE,
    skill        VARCHAR(100)  NOT NULL,
    PRIMARY KEY (training_id, skill)
);

-- The link of an online session is private: it leaves the public column "location"
ALTER TABLE training_session ADD COLUMN meeting_link VARCHAR(500);
UPDATE training_session SET meeting_link = location, location = NULL
    WHERE mode <> 'ONSITE' AND lower(location) LIKE 'http%';

-- FALSE when the admin blocks or deletes the account ("active" = the decision about the trainer profile)
ALTER TABLE trainer ADD COLUMN account_active BOOLEAN DEFAULT TRUE NOT NULL;

-- candidate-service (MS1) now keeps a copy of the certificates in the dossier: the ones issued before are
-- sent once more. Same id for the event and the certificate, so MS1 cannot store one twice.
INSERT INTO outbox_events (id, aggregate_id, event_type, routing_key, payload, created_at, attempts)
SELECT c.id, c.id, 'CertificateIssued', 'certificate.issued',
       '{"eventId":"' || c.id || '","eventType":"CertificateIssued","enrollmentId":"' || e.id
       || '","candidateId":"' || e.candidate_id || '","sessionId":"' || s.id || '","trainingId":"' || t.id
       || '","trainingTitle":"' || replace(replace(t.title, '\', '\\'), '"', '\"')
       || '","finalResult":"PASSED","certificateId":"' || c.id || '","certificateNumber":"' || c.certificate_number
       || '","verificationCode":"' || c.verification_code || '","issueDate":"' || c.issue_date || '"}',
       CURRENT_TIMESTAMP, 0
FROM certificate c
JOIN enrollment e ON e.id = c.enrollment_id
JOIN training_session s ON s.id = e.session_id
JOIN training t ON t.id = s.training_id;
