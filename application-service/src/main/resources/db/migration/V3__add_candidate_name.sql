-- =====================================================================
--  MS3 - name of the candidate, copied from the Keycloak token when they apply.
--  A snapshot (like the frozen CV reference): it lets recruiters and admins see a name
--  instead of an id, without calling another service.
--  Older applications keep NULL: the frontend then shows the id.
-- =====================================================================
ALTER TABLE applications ADD COLUMN candidate_username VARCHAR(100);
ALTER TABLE applications ADD COLUMN candidate_name VARCHAR(200);
