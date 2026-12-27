-- =====================================================================
--  MS3 - V4
--  1. Warning by an ADMIN: while an application is warned, the recruiter no longer sees it;
--     the candidate sees the reason and can edit it (this lifts the warning) or delete it.
--  2. Meeting link of a video interview (Jitsi Meet created automatically, or the recruiter's own link).
-- =====================================================================
ALTER TABLE applications ADD COLUMN warned BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE applications ADD COLUMN warning_reason VARCHAR(1000);
ALTER TABLE applications ADD COLUMN warned_at TIMESTAMP;
ALTER TABLE applications ADD COLUMN warned_by VARCHAR(100);

ALTER TABLE interviews ADD COLUMN meeting_link VARCHAR(500);
