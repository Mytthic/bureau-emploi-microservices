-- =====================================================================
--  MS3 application-service - initial schema (database application_db)
--  Run automatically by Flyway when the service starts.
--  NEVER edit this file once it has run: create V2__..., V3__... instead.
--
--  candidate_id, job_offer_id and cv_id are references to OTHER services
--  (MS1, MS2): no foreign key, because each service has its own database.
-- =====================================================================

CREATE TABLE applications (
    id               UUID          PRIMARY KEY,
    candidate_id     UUID          NOT NULL,
    job_offer_id     UUID          NOT NULL,
    cv_id            UUID          NOT NULL,
    submitted_cv_ref VARCHAR(255)  NOT NULL,
    cover_letter     VARCHAR(5000),
    status           VARCHAR(30)   NOT NULL,
    applied_at       TIMESTAMP     NOT NULL,
    -- one application per candidate and per job offer
    CONSTRAINT uk_applications_candidate_job UNIQUE (candidate_id, job_offer_id)
);
CREATE INDEX idx_applications_job_offer ON applications (job_offer_id);

CREATE TABLE application_history (
    id             UUID          PRIMARY KEY,
    application_id UUID          NOT NULL,
    old_status     VARCHAR(30),
    new_status     VARCHAR(30)   NOT NULL,
    changed_by     VARCHAR(100)  NOT NULL,
    changed_at     TIMESTAMP     NOT NULL,
    comment        VARCHAR(1000),
    CONSTRAINT fk_history_application FOREIGN KEY (application_id) REFERENCES applications (id)
);
CREATE INDEX idx_history_application ON application_history (application_id);

CREATE TABLE interviews (
    id                    UUID          PRIMARY KEY,
    application_id        UUID          NOT NULL,
    scheduled_at          TIMESTAMP     NOT NULL,
    duration_minutes      INTEGER       NOT NULL,
    mode                  VARCHAR(20)   NOT NULL,
    status                VARCHAR(20)   NOT NULL,
    recruiter_keycloak_id VARCHAR(100)  NOT NULL,
    CONSTRAINT fk_interview_application FOREIGN KEY (application_id) REFERENCES applications (id),
    CONSTRAINT ck_interview_duration CHECK (duration_minutes > 0)
);
CREATE INDEX idx_interviews_application ON interviews (application_id);

CREATE TABLE interview_evaluations (
    id                    UUID          PRIMARY KEY,
    interview_id          UUID          NOT NULL,
    score                 INTEGER       NOT NULL,
    feedback              VARCHAR(5000),
    recommendation        VARCHAR(30)   NOT NULL,
    evaluator_keycloak_id VARCHAR(100)  NOT NULL,
    evaluated_at          TIMESTAMP     NOT NULL,
    -- at most one evaluation per interview
    CONSTRAINT uk_evaluation_interview UNIQUE (interview_id),
    CONSTRAINT fk_evaluation_interview FOREIGN KEY (interview_id) REFERENCES interviews (id),
    -- score between 0 and 100
    CONSTRAINT ck_evaluation_score CHECK (score BETWEEN 0 AND 100)
);

