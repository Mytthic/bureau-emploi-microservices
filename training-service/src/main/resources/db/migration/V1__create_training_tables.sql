-- =====================================================================
--  MS4 - the 5 tables of the domain (MS4 document, sections 4, 6 and 10)
--  candidate_id and keycloak_user_id come from other systems: they are simple
--  references, WITHOUT foreign key (each microservice has its own database).
-- =====================================================================

CREATE TABLE trainer (
    id                UUID          PRIMARY KEY,
    keycloak_user_id  UUID          NOT NULL UNIQUE,   -- 1 Keycloak account = 1 trainer profile
    first_name        VARCHAR(100)  NOT NULL,
    last_name         VARCHAR(100)  NOT NULL,
    specialty         VARCHAR(150)  NOT NULL,
    qualification     VARCHAR(255),
    active            BOOLEAN       NOT NULL
);

CREATE TABLE training (
    id              UUID           PRIMARY KEY,
    trainer_id      UUID           NOT NULL REFERENCES trainer (id),
    title           VARCHAR(150)   NOT NULL,
    description     VARCHAR(4000)  NOT NULL,
    category        VARCHAR(100)   NOT NULL,
    duration_hours  INTEGER        NOT NULL,
    prerequisites   VARCHAR(1000),
    status          VARCHAR(20)    NOT NULL,
    created_at      TIMESTAMP      NOT NULL,
    CONSTRAINT ck_training_duration CHECK (duration_hours > 0),
    CONSTRAINT ck_training_status CHECK (status IN ('DRAFT', 'APPROVED', 'PUBLISHED', 'ARCHIVED'))
);
CREATE INDEX idx_training_status ON training (status);
CREATE INDEX idx_training_trainer ON training (trainer_id);

CREATE TABLE training_session (
    id           UUID          PRIMARY KEY,
    training_id  UUID          NOT NULL REFERENCES training (id),
    trainer_id   UUID          NOT NULL REFERENCES trainer (id),   -- who runs the session
    start_date   DATE          NOT NULL,
    end_date     DATE          NOT NULL,
    capacity     INTEGER       NOT NULL,
    location     VARCHAR(255),
    mode         VARCHAR(20)   NOT NULL,
    status       VARCHAR(20)   NOT NULL,
    CONSTRAINT ck_session_capacity CHECK (capacity > 0),
    CONSTRAINT ck_session_dates CHECK (end_date >= start_date),
    CONSTRAINT ck_session_mode CHECK (mode IN ('ONSITE', 'ONLINE', 'HYBRID')),
    CONSTRAINT ck_session_status CHECK (status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'))
);
CREATE INDEX idx_session_training ON training_session (training_id);
CREATE INDEX idx_session_trainer ON training_session (trainer_id);

CREATE TABLE enrollment (
    id                   UUID          PRIMARY KEY,
    session_id           UUID          NOT NULL REFERENCES training_session (id),
    candidate_id         UUID          NOT NULL,       -- Keycloak user id (same choice as MS3 and MS5)
    candidate_name       VARCHAR(200)  NOT NULL,       -- copied from the token, printed on the certificate
    enrollment_date      TIMESTAMP     NOT NULL,
    status               VARCHAR(20)   NOT NULL,
    progress_percentage  INTEGER       NOT NULL,
    final_result         VARCHAR(10),                  -- NULL until the trainer decides
    CONSTRAINT uq_enrollment_candidate_session UNIQUE (candidate_id, session_id),
    CONSTRAINT ck_enrollment_progress CHECK (progress_percentage BETWEEN 0 AND 100),
    CONSTRAINT ck_enrollment_status CHECK (status IN ('REGISTERED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT ck_enrollment_result CHECK (final_result IN ('PASSED', 'FAILED'))
);
CREATE INDEX idx_enrollment_session ON enrollment (session_id);

CREATE TABLE certificate (
    id                  UUID          PRIMARY KEY,
    enrollment_id       UUID          NOT NULL UNIQUE REFERENCES enrollment (id),  -- at most 1 per enrollment
    certificate_number  VARCHAR(30)   NOT NULL UNIQUE,
    issue_date          DATE          NOT NULL,
    document_ref        VARCHAR(255)  NOT NULL,
    verification_code   VARCHAR(30)   NOT NULL UNIQUE
);
