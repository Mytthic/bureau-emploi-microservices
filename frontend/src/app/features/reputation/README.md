# MS5 reputation-service: frontend

| | |
|---|---|
| Owner | ammouna |
| Backend | `reputation-service` on port 8085 (always called **through the gateway**, `http://localhost:8080`) |
| Gateway paths | `/api/reviews`, `/api/recommendations`, `/api/follow-ups`, `/api/complaint-requests`, `/api/complaints`, `/api/mediation`, `/api/agents` |
| URL in the app | `http://localhost:4200/reputation` |
| Status | Example page done (reviews list for CANDIDAT and AGENT_MEDIATION). |

Company reviews, recommendations, employment follow-ups, complaints and mediation.

> This folder is the **complete example** of the template: copy its patterns (service, model, page with loading / error / empty / table, role-based content).

## What is in this folder

```
reputation/
├── README.md              ← this file
├── reputation.routes.ts      ← YOUR pages and who may open them (roles)
├── reputation.nav.ts         ← YOUR links in the top menu
├── pages/                 ← one folder per page (component)
│   └── reputation-home/   ← starter page (example)
├── services/              ← the calls to reputation-service (one class, e.g. `ReputationApi`)
└── models/                ← TypeScript interfaces = your Java DTOs
```

You can change **everything in this folder**. Do not change files outside it without telling the team
(see [CONTRIBUTING.md](../../../../CONTRIBUTING.md)).

## Checklist for a new page

- [ ] `npx ng generate component features/reputation/pages/<page-name>`
- [ ] Interfaces in `models/` (same fields as your DTO in Swagger: http://localhost:8085/swagger-ui.html)
- [ ] Calls in `services/` using `ApiService` (`import { ApiService } from '@core/api/api.service'`)
- [ ] Page starts with `<app-page-header>` and uses the UI kit (`import { ... } from '@shared/ui'`)
- [ ] Route added in `reputation.routes.ts`, with `canActivate: [authGuard]` and `data: { roles: [...] }` if needed
- [ ] Link added in `reputation.nav.ts`
- [ ] `npm run build` and `npm test` pass
