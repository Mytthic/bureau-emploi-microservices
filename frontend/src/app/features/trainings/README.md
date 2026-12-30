# MS4 training-service: frontend

|                |                                                                                                  |
| -------------- | ------------------------------------------------------------------------------------------------ |
| Owner          | _(write your name here)_                                                                         |
| Backend        | `training-service` on port 8084 (always called **through the gateway**, `http://localhost:8080`) |
| Gateway paths  | `/api/trainings`, `/api/sessions`, `/api/enrollments`, `/api/certificates`, `/api/trainers`      |
| URL in the app | `http://localhost:4200/trainings`                                                                |
| Status         | Connected to the real backend, and to candidate-service for the enrollments.                     |

Trainings, sessions, enrollments and certificates. `GET /api/trainings/**` and `GET /api/certificates/verify/**` are public.

> Model to copy: [`features/reputation`](../reputation/README.md) (MS5), which already loads real data from the gateway.

## The pages

| URL | Who | Page |
|---|---|---|
| `/trainings` | everyone | `training-home`: catalogue, search, categories, "Trainings for you" (candidate) |
| `/trainings/:id` | everyone | `training-detail`: sessions, seats left, enroll |
| `/trainings/my-enrollments` | CANDIDAT | `my-enrollments`: progress, meeting link, cancel, certificate |
| `/trainings/trainer` | FORMATEUR | `trainer-space`: profile, trainings, sessions |
| `/trainings/sessions/:id` | FORMATEUR | `session-manage`: start, progress, results, certificates |
| `/trainings/admin` | ADMIN | `training-admin`: approve, refuse with a reason, archive, activate trainers |
| `/trainings/verify` | everyone | `verify-certificate`: is this certificate real? |

`dialogs/` = the 2 pop-up forms, `services/trainings.api.ts` = all the calls to the backend,
`models/training.model.ts` = the same fields as the Java DTOs.

## Checklist for a new page

- [ ] `npx ng generate component features/trainings/pages/<page-name>`
- [ ] Interfaces in `models/` (same fields as your DTO in Swagger: http://localhost:8084/swagger-ui.html)
- [ ] Calls in `services/` using `ApiService` (`import { ApiService } from '@core/api/api.service'`)
- [ ] Page starts with `<app-page-header>` and uses the UI kit (`import { ... } from '@shared/ui'`)
- [ ] Route added in `trainings.routes.ts`, with `canActivate: [authGuard]` and `data: { roles: [...] }` if needed
- [ ] Link added in `trainings.nav.ts`
- [ ] `npm run build` and `npm test` pass
