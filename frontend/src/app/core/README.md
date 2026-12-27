# core/: shared plumbing (do not change alone)

Everything the whole app needs, written once. **Ask the team before changing a file here**,
because every page depends on it.

| Folder / file | What it does | You use it like this |
|---|---|---|
| `auth/roles.ts` | The 5 Keycloak roles as constants | `Role.RECRUTEUR` |
| `auth/auth.service.ts` | Who is logged in, their roles, login / logout | `inject(AuthService).hasRole(Role.ADMIN)` |
| `auth/auth.guards.ts` | Blocks a page if not logged in or wrong role | `canActivate: [authGuard], data: { roles: [...] }` |
| `auth/keycloak.config.ts` | Keycloak setup + which URLs get the token | nothing, it is automatic |
| `api/api.service.ts` | The only way to call the backend (gateway URL added for you) | `inject(ApiService).get<Job[]>('/api/jobs')` |
| `api/http-error.interceptor.ts` | Shows a message when a call fails (401, 403, 503, ...) | nothing, it is automatic |
| `layout/shell/` | Frame of every page: header + page + footer | nothing |
| `layout/header/` | Top bar: logo, menu, login / user menu | nothing |
| `layout/footer/` | Footer | nothing |
| `layout/navigation.ts` | Builds the menu from each feature's `*.nav.ts` | add your links in **your** `*.nav.ts`, not here |
| `layout/nav-filter.ts` | Hides links the user's roles don't allow | nothing |

Import with the short path: `import { AuthService } from '@core/auth/auth.service';`
