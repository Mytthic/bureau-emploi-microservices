CREATE TABLE candidate (
    id               UUID PRIMARY KEY,
    keycloak_user_id UUID         NOT NULL UNIQUE,
    first_name       VARCHAR(100) NOT NULL,
    last_name        VARCHAR(100) NOT NULL,
    phone            VARCHAR(30),
    city             VARCHAR(100),
    education_level  VARCHAR(100),
    status           VARCHAR(20)  NOT NULL
);

CREATE TABLE cv (
    id           UUID PRIMARY KEY,
    candidate_id UUID         NOT NULL REFERENCES candidate (id) ON DELETE CASCADE,
    file_name    VARCHAR(255) NOT NULL,
    storage_key  VARCHAR(255) NOT NULL UNIQUE,
    is_primary   BOOLEAN      NOT NULL DEFAULT FALSE,
    uploaded_at  TIMESTAMP    NOT NULL
);
-- Au maximum un CV principal par candidat
CREATE UNIQUE INDEX uq_cv_primary_per_candidate ON cv (candidate_id) WHERE is_primary = TRUE;

CREATE TABLE diploma (
    id              UUID PRIMARY KEY,
    candidate_id    UUID         NOT NULL REFERENCES candidate (id) ON DELETE CASCADE,
    title           VARCHAR(200) NOT NULL,
    institution     VARCHAR(200) NOT NULL,
    specialty       VARCHAR(200),
    graduation_year INTEGER      NOT NULL
);

CREATE TABLE experience (
    id           UUID PRIMARY KEY,
    candidate_id UUID         NOT NULL REFERENCES candidate (id) ON DELETE CASCADE,
    position     VARCHAR(200) NOT NULL,
    company      VARCHAR(200) NOT NULL,
    start_date   DATE         NOT NULL,
    end_date     DATE,
    description  VARCHAR(2000)
);

CREATE TABLE skill (
    id       UUID PRIMARY KEY,
    name     VARCHAR(100) NOT NULL UNIQUE,
    category VARCHAR(100)
);

CREATE TABLE candidate_skill (
    id               UUID PRIMARY KEY,
    candidate_id     UUID        NOT NULL REFERENCES candidate (id) ON DELETE CASCADE,
    skill_id         UUID        NOT NULL REFERENCES skill (id),
    level            VARCHAR(20) NOT NULL,
    years_experience INTEGER,
    CONSTRAINT uq_candidate_skill UNIQUE (candidate_id, skill_id)
);

CREATE TABLE job_preference (
    id               UUID PRIMARY KEY,
    candidate_id     UUID         NOT NULL UNIQUE REFERENCES candidate (id) ON DELETE CASCADE,
    desired_position VARCHAR(200) NOT NULL,
    preferred_city   VARCHAR(100),
    contract_type    VARCHAR(20)  NOT NULL,
    remote_accepted  BOOLEAN      NOT NULL DEFAULT FALSE
);
