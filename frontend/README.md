# Frontend: Bureau Emploi (Angular)

The **shared** web app of the 5 microservices. Everybody builds their screens **inside this one
app**, with the same layout, login and design, so the final integration is just "merge the branches".

## Start here (teammates)

1. **Run the app**: section 1 below (`npm install` then `npm start`).
2. **Open your folder**: `src/app/features/<your-service>/` and read its `README.md`.
3. **Add your pages**: follow [CONTRIBUTING.md](CONTRIBUTING.md) (step by step, with code to copy).
4. **Look at the design**: http://localhost:4200/ui-kit, and copy from the MS5 example in
   `src/app/features/reputation/`.

| Microservice | Your folder | URL in the app | Owner |
|---|---|---|---|
| MS1 candidate-service | [`features/candidates`](src/app/features/candidates/README.md) | `/candidates` | _TBD_ |
| MS2 job-service | [`features/jobs`](src/app/features/jobs/README.md) | `/jobs` | _TBD_ |
| MS3 application-service | [`features/applications`](src/app/features/applications/README.md) | `/applications` | _TBD_ |
| MS4 training-service | [`features/trainings`](src/app/features/trainings/README.md) | `/trainings` | _TBD_ |
| MS5 reputation-service | [`features/reputation`](src/app/features/reputation/README.md) | `/reputation` | ammouna |

**Golden rule: you only change files inside your own feature folder.** Everything else is shared.

## Tech stack

| | |
|---|---|
| Framework | **Angular 22** (standalone components, signals) |
| UI library | **Angular Material 3** (Google's official component library for Angular) |
| Login | **Keycloak** with `keycloak-angular`, realm `bureau-emploi`, public client `frontend` (PKCE S256) |
| Backend | Every call goes to the **API Gateway** `http://localhost:8080` |
| Port | http://localhost:4200 |
| Language of the screens | English |

## 1. Run it

Requirements: Node 22.22+, 24.15+ or 26+, and npm (`node -v` to check).

```bash
cd frontend
npm install        # first time only (and after someone adds a library)
npm start          # = ng serve, then open http://localhost:4200
```

To log in, the backend must be running (see the main README): Docker (Keycloak on 8180), then
Eureka, Config Server and the Gateway. Test users: `ahmed / ahmed123` (CANDIDAT),
`sarah / sarah123` (RECRUTEUR), `mohamed / mohamed123` (FORMATEUR), `nadia / nadia123`
(AGENT_MEDIATION), `admin / admin123` (ADMIN).

On the home page, **Test the connection** calls `GET /api/test/hello` (MS0 test-service). If it says
"Hello ahmed, the whole chain works!", the frontend, Keycloak, the gateway and Eureka are all OK.

Other commands:

```bash
npm test           # unit tests (Vitest)
npm run build      # production build in dist/
```

## 2. How it works (in short)

1. **Login**: when the app starts, `keycloak-angular` asks Keycloak whether the user is already
   logged in (`check-sso`). Clicking **Log in** opens the Keycloak login page, which then sends the
   user back to the app with a token.
2. **Token**: an HTTP interceptor adds `Authorization: Bearer <token>` to every request that goes
   to `http://localhost:8080/api/...`, and refreshes the token before it expires.
3. **Roles**: the roles come from the token (`realm_access.roles`). The top menu only shows the links
   allowed for the user's roles, and `authGuard` blocks pages the user may not open.
   The gateway and the services still check the token: the frontend only hides things.
4. **Errors**: a second interceptor shows a message when a call fails (401, 403, 503, ...).

## 3. Folder structure

Each important folder has its own `README.md` explaining what is inside.

```
src/
├── environments/environment.ts   ← gateway URL, Keycloak settings, app name (one place)
├── styles.scss                   ← global theme (colours, fonts) + layout helper classes
├── styles/_theme-colors.scss     ← colour palettes (generated, do not edit by hand)
└── app/
    ├── app.config.ts             ← Keycloak, router, HttpClient + interceptors
    ├── app.routes.ts             ← one lazy-loaded block per microservice
    ├── core/                     ← shared plumbing, do not change without telling the team (README inside)
    │   ├── auth/                 ← AuthService, authGuard, Role constants, Keycloak config
    │   ├── api/                  ← ApiService (calls the gateway), error interceptor
    │   └── layout/               ← shell, header (top menu), footer, navigation
    ├── shared/                   ← the UI kit everybody reuses (README inside)
    │   ├── ui/                   ← UI kit: page header, empty state, loading, status badge, dialog
    │   └── services/             ← NotificationService (snackbars), ConfirmService (dialogs)
    ├── pages/                    ← home, UI kit catalogue, forbidden, not found
    └── features/                 ← ONE FOLDER PER MICROSERVICE
        ├── candidates/           ← MS1 candidate-service
        ├── jobs/                 ← MS2 job-service
        ├── applications/         ← MS3 application-service
        ├── trainings/            ← MS4 training-service
        └── reputation/           ← MS5 reputation-service (complete example to copy)
```

Each feature folder has the same shape:

```
features/jobs/
├── README.md          ← owner, gateway paths, checklist
├── jobs.routes.ts     ← your pages (URLs under /jobs)
├── jobs.nav.ts        ← your links in the top menu, with the roles that see them
├── pages/             ← one folder per page (component)
├── services/          ← the calls to your service through the gateway
└── models/            ← TypeScript interfaces of your DTOs
```

### Short imports

Use the short paths instead of `../../../..`:

| Write | Points to |
|---|---|
| `@core/...` | `src/app/core/...` (e.g. `@core/auth/auth.service`) |
| `@shared/...` | `src/app/shared/...` (e.g. `@shared/ui`) |
| `@features/...` | `src/app/features/...` |
| `@env` | `src/environments/environment.ts` |

Inside your own feature folder, keep normal relative imports (`../../services/jobs.api`).

**Where to add your pages: read [CONTRIBUTING.md](CONTRIBUTING.md).**
To see every shared component, open http://localhost:4200/ui-kit.
