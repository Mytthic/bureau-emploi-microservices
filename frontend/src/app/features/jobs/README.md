# MS2 job-service: frontend

| | |
|---|---|
| Owner | _(write your name here)_ |
| Backend | `job-service` on port 8082 (always called **through the gateway**, `http://localhost:8080`) |
| Gateway paths | `/api/jobs`, `/api/recruiters` |
| URL in the app | `http://localhost:4200/jobs` |
| Status | Starter page only: replace it with your screens. |

Job offers and recruiter companies. `GET /api/jobs/**` is public (visitors can see offers).

> Model to copy: [`features/reputation`](../reputation/README.md) (MS5), which already loads real data from the gateway.

## What is in this folder

```
jobs/
├── README.md              ← this file
├── jobs.routes.ts      ← YOUR pages and who may open them (roles)
├── jobs.nav.ts         ← YOUR links in the top menu
├── pages/                 ← one folder per page (component)
│   └── ...         ← job-list, job-detail, my-jobs, job-form, job-review
├── services/              ← the calls to job-service (one class, e.g. `JobsApi`)
└── models/                ← TypeScript interfaces = your Java DTOs
```

You can change **everything in this folder**. Do not change files outside it without telling the team
(see [CONTRIBUTING.md](../../../../CONTRIBUTING.md)).

## Checklist for a new page

- [ ] `npx ng generate component features/jobs/pages/<page-name>`
- [ ] Interfaces in `models/` (same fields as your DTO in Swagger: http://localhost:8082/swagger-ui.html)
- [ ] Calls in `services/` using `ApiService` (`import { ApiService } from '@core/api/api.service'`)
- [ ] Page starts with `<app-page-header>` and uses the UI kit (`import { ... } from '@shared/ui'`)
- [ ] Route added in `jobs.routes.ts`, with `canActivate: [authGuard]` and `data: { roles: [...] }` if needed
- [ ] Link added in `jobs.nav.ts`
- [ ] `npm run build` and `npm test` pass
