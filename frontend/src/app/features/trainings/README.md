# MS4 training-service: frontend

| | |
|---|---|
| Owner | _(write your name here)_ |
| Backend | `training-service` on port 8084 (always called **through the gateway**, `http://localhost:8080`) |
| Gateway paths | `/api/trainings`, `/api/sessions`, `/api/enrollments`, `/api/certificates`, `/api/trainers` |
| URL in the app | `http://localhost:4200/trainings` |
| Status | Starter page only: replace it with your screens. |

Trainings, sessions, enrollments and certificates. `GET /api/trainings/**` is public.

> Model to copy: [`features/reputation`](../reputation/README.md) (MS5), which already loads real data from the gateway.

## What is in this folder

```
trainings/
├── README.md              ← this file
├── trainings.routes.ts      ← YOUR pages and who may open them (roles)
├── trainings.nav.ts         ← YOUR links in the top menu
├── pages/                 ← one folder per page (component)
│   └── training-home/   ← starter page, replace it
├── services/              ← the calls to training-service (one class, e.g. `TrainingsApi`)
└── models/                ← TypeScript interfaces = your Java DTOs
```

You can change **everything in this folder**. Do not change files outside it without telling the team
(see [CONTRIBUTING.md](../../../../CONTRIBUTING.md)).

## Checklist for a new page

- [ ] `npx ng generate component features/trainings/pages/<page-name>`
- [ ] Interfaces in `models/` (same fields as your DTO in Swagger: http://localhost:8084/swagger-ui.html)
- [ ] Calls in `services/` using `ApiService` (`import { ApiService } from '@core/api/api.service'`)
- [ ] Page starts with `<app-page-header>` and uses the UI kit (`import { ... } from '@shared/ui'`)
- [ ] Route added in `trainings.routes.ts`, with `canActivate: [authGuard]` and `data: { roles: [...] }` if needed
- [ ] Link added in `trainings.nav.ts`
- [ ] `npm run build` and `npm test` pass
