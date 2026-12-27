# How to add your pages (read this first)

Goal: 5 people, 1 app, 1 design. If everybody follows these rules, merging is easy.

## The 5 rules

1. **Work only in your feature folder** `src/app/features/<your-service>/`.
   `core/`, `shared/`, `app.routes.ts`, `app.config.ts` and `styles.scss` are shared:
   ask the team before changing them (a change there affects everybody).
2. **Always call the backend through `ApiService`** (it goes to the gateway on 8080 and the token is
   added for you). Never write `http://localhost:808x` in a page, and never call a service directly.
3. **Use Angular Material and the UI kit** (`shared/ui`), never another UI library or Bootstrap.
   Every page starts with `<app-page-header>`. Look at http://localhost:4200/ui-kit and copy from there.
4. **No hard-coded colours.** Use the theme variables: `var(--mat-sys-primary)`,
   `var(--mat-sys-error)`, `var(--app-success)`, ... For a status, use `<app-status-badge>`.
5. **Use the `Role` constants** (`Role.RECRUTEUR`), not the strings `'RECRUTEUR'`.

## Step by step: add a page

Example: MS2 wants a page "My job offers" for recruiters at `/jobs/mine`.

**1. Create the component** (from the `frontend` folder):

```bash
npx ng generate component features/jobs/pages/my-offers
```

**2. Describe your data** in `features/jobs/models/job.model.ts` (same fields as your Java DTO,
see your Swagger page):

```ts
export interface Job {
  id: string;
  title: string;
  city: string;
  status: string;
}
```

**3. Write the calls** in `features/jobs/services/jobs.api.ts`:

```ts
import { Injectable, inject } from '@angular/core';
import { map } from 'rxjs';
import { ApiService, ListOrPage, asList } from '@core/api/api.service';
import { Job } from '../models/job.model';

@Injectable({ providedIn: 'root' })
export class JobsApi {
  private api = inject(ApiService);

  myOffers() {
    return this.api.get<ListOrPage<Job>>('/api/jobs/mine').pipe(map(asList));
  }

  create(body: Partial<Job>) {
    return this.api.post<Job>('/api/jobs', body);
  }
}
```

**4. Build the page** using the UI kit. The best model to copy is
`features/reputation/pages/reputation-home/` (loading, error, empty list, table, badges, roles).

**5. Add the route** in `features/jobs/jobs.routes.ts`:

```ts
{
  path: 'mine',                 // => /jobs/mine
  component: MyOffers,
  canActivate: [authGuard],     // must be logged in
  data: { roles: [Role.RECRUTEUR] },   // ...and be a recruiter (else /forbidden)
  title: 'My job offers',       // browser tab title
},
```

**6. Add the link** to the top menu, in `features/jobs/jobs.nav.ts`:

```ts
{ label: 'My job offers', icon: 'list_alt', route: '/jobs/mine', roles: [Role.RECRUTEUR] },
```

With one link, your section shows as a simple link in the menu. With 2 links or more, it becomes a
dropdown named after your section `title` (for example "Job offers ▾"). On phones, all links go into
the menu button.

Icons: pick any name from https://fonts.google.com/icons (e.g. `work`, `school`, `person`).

Done: log in as `sarah`, the link appears in the top menu.

## Useful things you get for free

| Need | Use |
|---|---|
| Who is logged in | `auth = inject(AuthService)` then `auth.username()`, `auth.userId()`, `auth.roles()`, `auth.hasRole(Role.ADMIN)` |
| Show/hide part of a page by role | `@if (auth.hasRole(Role.RECRUTEUR)) { ... }` |
| Success / error message | `inject(NotificationService).success('Saved')` |
| "Are you sure?" dialog | `inject(ConfirmService).ask({ title, message, danger: true })` |
| Page title + buttons | `<app-page-header title="..." subtitle="..." icon="work">buttons</app-page-header>` |
| Spinner | `<app-loading-state />` |
| Empty list | `<app-empty-state icon="inbox" title="No offers yet" />` |
| Coloured status | `<app-status-badge [status]="job.status" />` (add your statuses in `status-badge.ts` if needed) |
| Card grid / form grid / table scroll | classes `card-grid`, `form-grid` + `full-width`, `table-wrapper` |
| Error messages for HTTP errors | automatic (to handle one yourself, see `SKIP_ERROR_TOAST`) |

## Git

- Create your branch from the latest `main`: `feature/frontend-<service>` (e.g. `feature/frontend-jobs`).
- Commit only your feature folder (plus `status-badge.ts` if you added statuses).
- If you really need to change something in `core/` or `shared/`, make it a small separate pull request
  and tell the team.
- Before a pull request: `npm run build` and `npm test` must pass.

## Common problems

| Problem | Fix |
|---|---|
| "Cannot reach the server" | The gateway (8080) is not running |
| 401 | Token expired or you are not logged in: log in again |
| 403 | Your user does not have the role required by the gateway or the service |
| 503 | Your service is not started, or not yet in Eureka (wait 30 s) |
| CORS error in the console | `http://localhost:4200` must be in the gateway CORS config (`config-repo/api-gateway.yml`) |
| Login loops or "Invalid redirect uri" | In Keycloak, client `frontend` must allow `http://localhost:4200/*` |
| Icons show as text | You are offline (icons and fonts come from Google Fonts) |
