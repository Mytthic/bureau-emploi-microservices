-- account_active: false when user-service (MS0) blocks the account. Such a candidate leaves the directory.
-- visible_to_recruiters: the choice of the candidate.
ALTER TABLE candidate ADD COLUMN account_active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE candidate ADD COLUMN visible_to_recruiters BOOLEAN NOT NULL DEFAULT TRUE;

-- The education level is now chosen in a list. The usual texts are translated; an unknown text stays
-- as it is until the candidate chooses a level.
UPDATE candidate SET education_level = CASE
    WHEN lower(education_level) LIKE '%doctorat%' OR lower(education_level) LIKE '%phd%' THEN 'PhD'
    WHEN lower(education_level) LIKE '%ing_nieur%' OR lower(education_level) LIKE '%engineer%' THEN 'Engineer'
    WHEN lower(education_level) LIKE '%master%' OR lower(education_level) LIKE '%mast_re%' THEN 'Master'
    WHEN lower(education_level) LIKE '%licence%' OR lower(education_level) LIKE '%bachelor%' THEN 'Bachelor'
    WHEN lower(education_level) LIKE '%bts%' OR lower(education_level) LIKE '%btp%'
        OR lower(education_level) LIKE '%vocational%' THEN 'Vocational diploma'
    WHEN lower(education_level) IN ('bac', 'baccalaureat', 'baccalauréat', 'baccalaureate') THEN 'Baccalaureate'
    ELSE education_level
END
WHERE education_level IS NOT NULL;

-- An experience is no longer needed for a complete dossier (a new graduate has none).
UPDATE candidate c SET status = 'COMPLETE'
WHERE coalesce(trim(c.phone), '') <> '' AND coalesce(trim(c.city), '') <> '' AND coalesce(trim(c.education_level), '') <> ''
  AND EXISTS (SELECT 1 FROM cv WHERE cv.candidate_id = c.id)
  AND EXISTS (SELECT 1 FROM diploma d WHERE d.candidate_id = c.id)
  AND EXISTS (SELECT 1 FROM candidate_skill s WHERE s.candidate_id = c.id)
  AND EXISTS (SELECT 1 FROM job_preference p WHERE p.candidate_id = c.id);
