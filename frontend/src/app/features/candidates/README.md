# MS1 candidate-service: frontend

| | |
|---|---|
| Owner | _(write your name here)_ |
| Backend | `candidate-service` on port 8081 (always called **through the gateway**, `http://localhost:8080`) |
| Gateway paths | `/api/candidates`, `/api/skills` |
| URL in the app | `http://localhost:4200/candidates` |
| Status | Starter page only: replace it with your screens. |

Candidate profiles, CVs and skills.

> Model to copy: [`features/reputation`](../reputation/README.md) (MS5), which already loads real data from the gateway.

## What is in this folder

```
candidates/
├── README.md              ← this file
├── candidates.routes.ts      ← YOUR pages and who may open them (roles)
├── candidates.nav.ts         ← YOUR links in the top menu
├── pages/                 ← one folder per page (component)
│   └── candidate-home/   ← starter page, replace it
├── services/              ← the calls to candidate-service (one class, e.g. `CandidatesApi`)
└── models/                ← TypeScript interfaces = your Java DTOs
```

You can change **everything in this folder**. Do not change files outside it without telling the team
(see [CONTRIBUTING.md](../../../../CONTRIBUTING.md)).

## Checklist for a new page

- [ ] `npx ng generate component features/candidates/pages/<page-name>`
- [ ] Interfaces in `models/` (same fields as your DTO in Swagger: http://localhost:8081/swagger-ui.html)
- [ ] Calls in `services/` using `ApiService` (`import { ApiService } from '@core/api/api.service'`)
- [ ] Page starts with `<app-page-header>` and uses the UI kit (`import { ... } from '@shared/ui'`)
- [ ] Route added in `candidates.routes.ts`, with `canActivate: [authGuard]` and `data: { roles: [...] }` if needed
- [ ] Link added in `candidates.nav.ts`
- [ ] `npm run build` and `npm test` pass
