# MS1 candidate-service: frontend

| | |
|---|---|
| Owner | Eya Mallouli |
| Backend | `candidate-service` on port 8081 (always called **through the gateway**, `http://localhost:8080`) |
| Gateway paths | `/api/candidates`, `/api/skills` |
| URL in the app | `http://localhost:4200/candidates` |
| Status | Implemented (candidate dossier, recruiter/mediation directory & profile view, skills catalogue). |

## Implemented pages

- `/candidates` (`CandidateHome`): full professional dossier for `CANDIDAT` (profile create/edit, completion progress, CVs upload/primary/download/delete, diplomas CRUD, experiences CRUD, skills declaration/update/remove, job preferences) and directory fallback for `RECRUTEUR`, `AGENT_MEDIATION`, `ADMIN`.
- `/candidates/directory` (`CandidateDirectory`): searchable/filterable list of candidates (`RECRUTEUR`, `AGENT_MEDIATION`, `ADMIN`).
- `/candidates/:id` (`CandidateProfileView`): authorized limited dossier view (`RECRUTEUR`, `AGENT_MEDIATION`, `ADMIN`).
- `/candidates/skills` (`SkillsCatalogue`): public skills catalogue (`GET /api/skills`) with skill creation for `ADMIN` (`POST /api/skills`).

## Checklist

- [x] Interfaces in `models/candidate.model.ts` matching `CandidateDtos.java`
- [x] Gateway calls in `services/candidates.api.ts` using `ApiService` / `HttpClient`
- [x] Pages use `<app-page-header>` and `@shared/ui` components
- [x] Routes configured in `candidates.routes.ts` with `authGuard` and `Role` constants
- [x] Navigation links configured in `candidates.nav.ts`
- [x] `npm run build` and `npm test` pass
