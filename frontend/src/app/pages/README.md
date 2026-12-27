# pages/: general pages (not linked to one microservice)

| Page | URL |
|---|---|
| `home/` | `/`: welcome, shortcuts for the user's role, backend connection check |
| `ui-kit/` | `/ui-kit`: catalogue of the shared design (buttons, forms, table, badges, cards) |
| `forbidden/` | `/forbidden`: shown when the user's role does not allow a page |
| `not-found/` | any unknown URL |

Pages of a microservice do **not** go here: they go in `features/<your-service>/pages/`.
