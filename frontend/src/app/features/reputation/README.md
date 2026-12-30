# MS5 reputation-service: frontend

| | |
|---|---|
| Owner | Mohamed Aziz Abidi |
| Backend | `reputation-service` on port 8085 (always called **through the gateway**, `http://localhost:8080`) |
| Gateway paths | `/api/reviews`, `/api/recommendations`, `/api/follow-ups`, `/api/complaint-requests`, `/api/complaints`, `/api/mediation`, `/api/agents` |
| URL in the app | `http://localhost:4200/reputation` |
| Status | Screens done for CANDIDAT, RECRUTEUR, AGENT_MEDIATION and ADMIN. |

Company reviews, recommendations, employment follow-ups, complaints and mediation.

> This folder is the **complete example** of the template: copy its patterns (service, model, page with loading / error / empty / table, role-based content).

## Pages

| URL (after `/reputation`) | Who | What |
|---|---|---|
| *(empty)* | everyone logged in | Agent: dashboard with counts. Others: shortcuts |
| `/company-reviews` | everyone, visitors too | All the companies with their rating. A recruiter opens their own company, `?company=all` shows them the list |
| `/company-reviews?company=<id>` | everyone, visitors too | Public reviews of one company. The recruiter can reply to or contest the ones about their company |
| `/my-reviews` | CANDIDAT | My reviews, write a review, correct a refused one |
| `/recommendations` | CANDIDAT, RECRUTEUR | Write one, read the ones about me or about a candidate, contest |
| `/my-complaint-requests` | CANDIDAT | Ask for help, follow the case |
| `/my-follow-ups` | CANDIDAT | My follow-ups, report a problem, write a review when the hire is confirmed |
| `/review-moderation`, `/recommendation-moderation` | AGENT_MEDIATION, ADMIN (read only) | Publish / approve or reject |
| `/complaint-requests` | AGENT_MEDIATION, ADMIN (read only) | Take a request, then accept or reject it |
| `/complaints`, `/complaints/<id>` | AGENT_MEDIATION (own cases), ADMIN (read only) | Mediation log, resolve, escalate |
| `/follow-ups` | AGENT_MEDIATION, ADMIN (read only) | Confirm the hire, "Did not start", close (they open by themselves when an application is accepted) |
| `/agent-profile` | AGENT_MEDIATION | Create the agent profile (needed once, first login) |
| `/agents` | ADMIN | Activate or deactivate an agent, give their open cases to another agent |

## What is in this folder

```
reputation/
├── reputation.routes.ts   ← the pages and who may open them
├── reputation.nav.ts      ← the links in the top menu
├── reputation.scss        ← styles shared by the pages
├── pages/                 ← one folder per page
├── ui/                    ← small components used by several pages (form dialog, cards, stars)
├── services/
│   ├── reputation.api.ts  ← all the calls to MS5
│   ├── companies.ts       ← the names of the companies (MS2), so no id is shown
│   ├── candidates.ts      ← the names of the candidates (MS1), and the search by name
│   ├── company-ratings.ts ← the ratings of the companies, used by the job offers
│   ├── loader.ts          ← loading / failed / data signals, used by every page
│   ├── agent-session.ts   ← the profile of the logged-in agent
│   └── my-identity.ts     ← my candidateId / recruiterId
├── guards/                ← sends an agent without a profile to /agent-profile
└── models/                ← TypeScript interfaces = the Java DTOs
```

**How a form works:** a page calls `FormDialogService.open({ title, fields, submit })`. The dialog
checks the fields (same rules as the Java DTO), calls `submit`, and closes only if the backend accepts.

## Names, never ids

The backend stores the **Keycloak id** of a person as candidateId and recruiterId. The user never
sees or types an id:

- `<app-company-name [id]>` and `<app-company-picker>`: the companies of MS2.
- `<app-candidate-name [id]>` and `<app-candidate-picker>`: the candidates of MS1. A person who did
  not create their dossier in MS1 has no name there: the page shows "Name not available".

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
