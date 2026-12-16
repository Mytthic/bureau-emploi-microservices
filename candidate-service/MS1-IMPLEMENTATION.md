# MS1 – notes d'implémentation (complète le README de ce dossier)

Conforme au guide MS1 : 7 entités (Candidate, CV, Diploma, Experience, Skill, CandidateSkill, JobPreference),
les 11 endpoints de la section 9, et les règles de la section 10.

- `UNIQUE(keycloakUserId)`, `UNIQUE(candidate_id, skill_id)`, une seule `JobPreference` par candidat.
- Un seul CV principal : index unique partiel PostgreSQL (migration Flyway `V1`), changement atomique + contrôle de propriété.
- CV stockés hors SQL (`app.storage.location`, variable `CV_STORAGE_PATH`) ; seule la `storageKey` est en base, jamais exposée.
- Complétude : indicateur `INCOMPLETE` / `COMPLETE`, sans blocage.
- Événements asynchrones RabbitMQ (`bureau.exchange`) via Transactional Outbox (`outbox_event`, migration `V3`).
- Le profil est lié au claim `sub` du JWT (`keycloakUserId`) ; aucun mot de passe, aucune table User.

Droits : CANDIDAT (`/api/candidates/me/**`), RECRUTEUR / AGENT_MEDIATION / ADMIN (`GET /api/candidates`, `GET /api/candidates/{id}`, `GET /api/candidates/{id}/profile`, vue limitée),
ADMIN (`POST /api/skills`). `GET /api/skills` et `GET /api/skills/{id}` sont publics (comme dans la passerelle).
Endpoints `/api/internal/**` : réservés aux rôles SERVICE / ADMIN, non routés par la passerelle.
