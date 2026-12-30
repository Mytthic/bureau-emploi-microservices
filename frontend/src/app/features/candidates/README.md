# MS1 candidate-service: frontend

| | |
|---|---|
| Owner | Eya Mallouli |
| Backend | `candidate-service` on port 8081 (always called **through the gateway**, `http://localhost:8080`) |
| Gateway paths | `/api/candidates`, `/api/skills` |
| URL in the app | `http://localhost:4200/candidates` |
| Status | Implemented (candidate dossier, recruiter/mediation directory & profile view). |

## Implemented pages

- `/candidates/preview`: the candidate's own dossier as the recruiters see it (`CandidateProfileView` without id). `/candidates/:id` accepts the id of the dossier or of the user.
- `/candidates` (`CandidateHome`): full professional dossier for `CANDIDAT` (profile create/edit, completion progress, CVs upload/primary/download/delete, diplomas CRUD, experiences CRUD, skills typed by the candidate with suggestions (`GET /api/skills`), job preferences) and directory fallback for `RECRUTEUR`, `AGENT_MEDIATION`, `ADMIN`.
- `/candidates/directory` (`CandidateDirectory`): searchable/filterable list of candidates (`RECRUTEUR`, `AGENT_MEDIATION`, `ADMIN`).
- `/candidates/:id` (`CandidateProfileView`): authorized limited dossier view (`RECRUTEUR`, `AGENT_MEDIATION`, `ADMIN`).

## Checklist

- [x] Interfaces in `models/candidate.model.ts` matching `CandidateDtos.java`
- [x] Gateway calls in `services/candidates.api.ts` using `ApiService` / `HttpClient`
- [x] Pages use `<app-page-header>` and `@shared/ui` components
- [x] Routes configured in `candidates.routes.ts` with `authGuard` and `Role` constants
- [x] Navigation links configured in `candidates.nav.ts`
- [x] `npm run build` and `npm test` pass
