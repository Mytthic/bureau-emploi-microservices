# MS1 – notes d'implémentation (complète le README de ce dossier)

Conforme au guide MS1 : 7 entités (Candidate, CV, Diploma, Experience, Skill, CandidateSkill, JobPreference),
les 11 endpoints de la section 9, et les règles de la section 10.

- `UNIQUE(keycloakUserId)`, `UNIQUE(candidate_id, skill_id)`, une seule `JobPreference` par candidat.
- Un seul CV principal : index unique partiel PostgreSQL (migration Flyway `V1`), changement atomique + contrôle de propriété.
- CV stockés hors SQL (`app.storage.location`, variable `CV_STORAGE_PATH`) ; seule la `storageKey` est en base, jamais exposée.
- Complétude : indicateur `INCOMPLETE` / `COMPLETE`, sans blocage.
- Événements asynchrones RabbitMQ (`bureau.exchange`) via Transactional Outbox (`outbox_event`, migration `V3`).
- Attestations de MS4 : l'événement `certificate.issued` ajoute l'attestation au dossier (table `certificate`, migration `V6`).
- Le profil est lié au claim `sub` du JWT (`keycloakUserId`) ; aucun mot de passe, aucune table User.

Droits : CANDIDAT (`/api/candidates/me/**`), RECRUTEUR / AGENT_MEDIATION / ADMIN (`GET /api/candidates`, `GET /api/candidates/{id}`, `GET /api/candidates/{id}/profile`, `GET /api/candidates/{id}/cv` = CV principal, vue limitée sans téléphone). Pour `/profile` et `/cv`, `{id}` est l'id du dossier ou l'id Keycloak (celui d'une candidature MS3).

- **Annuaire** (`GET /api/candidates`) : chaque ligne contient les compétences. Un compte bloqué ou désactivé (événement `user.updated`, champ `enabled`) n'y apparaît pas. Un candidat avec `visibleToRecruiters = false` est caché aux recruteurs seulement ; une entreprise où il postule voit quand même son dossier.
- **`GET /api/candidates/me/profile`** : le candidat voit son dossier comme un recruteur.
- **Règles** : téléphone de 8 à 15 chiffres, niveau d'études choisi dans une liste, année de diplôme et dates d'expérience jamais dans le futur, contenu du CV vérifié (vrai PDF, DOC ou DOCX).
- **Complétude** : 5 sections ; l'expérience est facultative.
Compétences : le candidat tape un nom (`POST /api/candidates/me/skills`), une compétence existante est réutilisée, sinon elle est créée.
Noms pour les autres services (ids Keycloak, jamais affichés) : `GET /api/candidates/names?ids=` (tout utilisateur connecté, appelé par MS5 avec OpenFeign et par le front)
et `GET /api/candidates/search?name=` (CANDIDAT, RECRUTEUR, AGENT_MEDIATION, ADMIN ; 2 lettres minimum, 10 résultats maximum). Nom et ville seulement. `GET /api/skills` et `GET /api/skills/{id}` sont publics (comme dans la passerelle).
Endpoints `/api/internal/**` : réservés aux rôles SERVICE / ADMIN, non routés par la passerelle.
