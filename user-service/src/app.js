import express from 'express';
import { authenticated, hasRole } from './auth.js';
import { ApiError } from './errors.js';
import { measure, showMetrics } from './metrics.js';
import { openApi } from './openapi.js';
import { ROLES } from './roles.js';
import { readEnabled, readNewAccount, readProfile, readRole } from './validation.js';

/**
 * The endpoints:
 *   POST  /api/users/register             public   sign up (candidate, recruiter or trainer)
 *   GET   /api/users/me                   logged in  my account
 *   PUT   /api/users/me                   logged in  change my name and email
 *   POST  /api/users/me/deactivate        logged in  close my account
 *   GET   /api/notifications              logged in  my notifications, and how many are new
 *   POST  /api/notifications/read         logged in  I have read them all
 *   DELETE /api/notifications?until=     logged in  clear my list, up to this date
 *   GET   /api/admin/users?role=&search=  ADMIN    all the accounts
 *   POST  /api/admin/users                ADMIN    create an account with any role
 *   PATCH /api/admin/users/:id/enabled    ADMIN    block or unblock
 *   PUT   /api/admin/users/:id/role       ADMIN    change the role
 *   DELETE /api/admin/users/:id           ADMIN    delete an account that is blocked
 * They are described for Swagger in openapi.js: change it too.
 * Express 5 sends the errors of async functions to the error handler at the end.
 */
export function createApp(service, notifications, verifyToken) {
  const app = express();
  app.disable('x-powered-by');
  app.use(measure);
  app.use(express.json({ limit: '20kb' }));

  app.get('/actuator/health', (req, res) => res.json({ status: 'UP' }));
  app.get('/actuator/prometheus', showMetrics);
  app.get('/v3/api-docs', (req, res) => res.json(openApi));

  app.post('/api/users/register', async (req, res) => {
    res.status(201).json(await service.register(readNewAccount(req.body)));
  });

  const me = express.Router();
  me.use(authenticated(verifyToken));
  me.get('/', async (req, res) => res.json(await service.myAccount(req.user)));
  me.put('/', async (req, res) => {
    res.json(await service.updateMyAccount(req.user, readProfile(req.body)));
  });
  me.post('/deactivate', async (req, res) => {
    await service.deactivateMyAccount(req.user);
    res.status(204).end();
  });
  app.use('/api/users/me', me);

  const bell = express.Router();
  bell.use(authenticated(verifyToken));
  bell.get('/', async (req, res) => res.json(await notifications.mine(req.user)));
  bell.post('/read', async (req, res) => {
    await notifications.markAllRead(req.user);
    res.status(204).end();
  });
  bell.delete('/', async (req, res) => {
    const until = new Date(req.query.until ?? Date.now());
    if (Number.isNaN(until.getTime())) throw new ApiError(400, 'until must be a date');
    await notifications.clear(req.user, until);
    res.status(204).end();
  });
  app.use('/api/notifications', bell);

  const admin = express.Router();
  admin.use(authenticated(verifyToken), hasRole('ADMIN'));
  admin.get('/', async (req, res) => {
    const { role, search } = req.query;
    res.json(
      await service.list({
        role: ROLES.includes(role) ? role : undefined,
        search: typeof search === 'string' ? search.trim() : undefined,
      }),
    );
  });
  admin.post('/', async (req, res) => {
    res.status(201).json(await service.createByAdmin(readNewAccount(req.body, ROLES), req.user));
  });
  admin.patch('/:id/enabled', async (req, res) => {
    res.json(await service.setEnabled(userId(req), readEnabled(req.body), req.user));
  });
  admin.put('/:id/role', async (req, res) => {
    res.json(await service.setRole(userId(req), readRole(req.body), req.user));
  });
  admin.delete('/:id', async (req, res) => {
    await service.delete(userId(req), req.user);
    res.status(204).end();
  });
  app.use('/api/admin/users', admin);

  app.use((req, res) => res.status(404).json({ status: 404, message: 'Not found' }));

  app.use((error, req, res, next) => {
    if (res.headersSent) return next(error);
    const status = error.status ?? 500;
    if (status === 500) console.error(error);
    res.status(status).json({
      status,
      message: status === 500 ? 'Unexpected error' : error.message,
      fields: error.fields,
    });
  });

  return app;
}

/** The id goes into a URL of Keycloak, so only a real id is accepted. */
function userId(req) {
  const id = req.params.id;
  if (/^[0-9a-f-]{36}$/i.test(id)) return id;
  throw Object.assign(new Error('User not found'), { status: 404 });
}
