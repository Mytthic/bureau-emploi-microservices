# shared/: the UI kit everybody reuses

Use these pieces in your pages so the whole app looks the same.
See them all live at **http://localhost:4200/ui-kit**.

| Component / service | Use |
|---|---|
| `ui/page-header` | `<app-page-header title="..." subtitle="..." icon="work">buttons</app-page-header>`: top of every page |
| `ui/empty-state` | `<app-empty-state icon="inbox" title="No offers yet" />`: empty list or page to build |
| `ui/loading-state` | `<app-loading-state />`: spinner while loading |
| `ui/status-badge` | `<app-status-badge [status]="job.status" />`: coloured status pill |
| `ui/confirm-dialog` | used through `ConfirmService` below |
| `services/notification.service` | `inject(NotificationService).success('Saved')` / `.error('...')` |
| `services/confirm.service` | `inject(ConfirmService).ask({ title, message, danger: true }).subscribe(yes => ...)` |

Import with the short path: `import { PageHeader, EmptyState } from '@shared/ui';`

**Adding something here?** Only if at least 2 services need it. Tell the team, and add an example to
`pages/ui-kit` so everybody sees it. If your service has a new status (e.g. `INTERVIEW_PLANNED`), add
its colour in `ui/status-badge/status-badge.ts`.
