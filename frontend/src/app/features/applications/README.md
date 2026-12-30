# MS3 application-service: frontend

| | |
|---|---|
| Owner | _(write your name here)_ |
| Backend | `application-service` on port 8083 (always called **through the gateway**, `http://localhost:8080`) |
| Gateway paths | `/api/applications`, `/api/interviews` |
| URL in the app | `http://localhost:4200/applications` |
| Pages | My applications, Received applications, My interviews, All applications, page of one application |

Applications sent by candidates and interviews planned by recruiters.

> Model to copy: [`features/reputation`](../reputation/README.md) (MS5), which already loads real data from the gateway.

## What is in this folder

```
applications/
├── README.md              ← this file
├── applications.routes.ts      ← YOUR pages and who may open them (roles)
├── applications.nav.ts         ← YOUR links in the top menu
├── pages/                 ← one folder per page: application-home, my-applications, received-applications,
│                             my-interviews, all-applications, application-detail
├── components/            ← interview-card (one interview and its buttons), apply-button, the dialogs
├── services/              ← `ApplicationsApi` (the calls), and what several pages share (apply, plan an interview...)
└── models/                ← TypeScript interfaces = your Java DTOs
```

You can change **everything in this folder**. Do not change files outside it without telling the team
(see [CONTRIBUTING.md](../../../../CONTRIBUTING.md)).

## Checklist for a new page

- [ ] `npx ng generate component features/applications/pages/<page-name>`
- [ ] Interfaces in `models/` (same fields as your DTO in Swagger: http://localhost:8083/swagger-ui.html)
- [ ] Calls in `services/` using `ApiService` (`import { ApiService } from '@core/api/api.service'`)
- [ ] Page starts with `<app-page-header>` and uses the UI kit (`import { ... } from '@shared/ui'`)
- [ ] Route added in `applications.routes.ts`, with `canActivate: [authGuard]` and `data: { roles: [...] }` if needed
- [ ] Link added in `applications.nav.ts`
- [ ] `npm run build` and `npm test` pass
