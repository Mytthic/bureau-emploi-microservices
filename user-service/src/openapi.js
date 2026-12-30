/**
 * The documentation of the API (OpenAPI). In the Spring services it is generated from the controllers;
 * here it is written by hand. It is shown with the other services on http://localhost:8080/swagger-ui.html
 */
const TOKEN = [{ keycloak: [] }];
const ANY_ROLE = ['CANDIDAT', 'RECRUTEUR', 'FORMATEUR', 'AGENT_MEDIATION', 'ADMIN'];
const TEXT = { type: 'string' };

const schema = (name) => ({ $ref: `#/components/schemas/${name}` });
const json = (name) => ({ 'application/json': { schema: schema(name) } });
const body = (name) => ({ required: true, content: json(name) });
const ok = (name) => ({ description: 'OK', content: json(name) });
const error = (description) => ({ description, content: json('Error') });

const REFUSED = { 401: { description: 'No token, or not valid' }, 403: error('The role is not allowed') };
const ID = { name: 'id', in: 'path', required: true, schema: { type: 'string', format: 'uuid' } };

export const openApi = {
  openapi: '3.0.1',
  info: {
    title: 'MS0 - User Service',
    version: '1.0',
    description: 'Sign up, my account, and the administration of the accounts. Node.js, Express and MongoDB.',
  },
  // "/" = the address of the page: the gateway (8080) or this service
  servers: [{ url: '/' }],
  security: TOKEN,
  paths: {
    '/api/users/register': {
      post: {
        tags: ['Sign up'],
        summary: 'Create an account (candidate, recruiter or trainer)',
        security: [],
        requestBody: body('NewAccount'),
        responses: {
          201: { description: 'Created', content: json('Account') },
          400: error('A field is not valid'),
          409: error('The username or the email is already used'),
        },
      },
    },
    '/api/users/me': {
      get: { tags: ['My account'], summary: 'My account', responses: { 200: ok('Account'), 401: REFUSED[401] } },
      put: {
        tags: ['My account'],
        summary: 'Change my name and my email',
        requestBody: body('Profile'),
        responses: { 200: ok('Account'), 400: error('A field is not valid'), 401: REFUSED[401] },
      },
    },
    '/api/users/me/deactivate': {
      post: {
        tags: ['My account'],
        summary: 'Close my account. An administrator can activate it again',
        responses: { 204: { description: 'Closed' }, ...REFUSED },
      },
    },
    '/api/notifications': {
      get: {
        tags: ['Notifications'],
        summary: 'My 20 latest notifications, and how many are new. They come from the events of RabbitMQ',
        responses: { 200: ok('Notifications'), 401: REFUSED[401] },
      },
      delete: {
        tags: ['Notifications'],
        summary: 'Clear my notifications, up to a date (all of them without a date)',
        parameters: [{ name: 'until', in: 'query', schema: { type: 'string', format: 'date-time' } }],
        responses: { 204: { description: 'Deleted' }, 400: error('until is not a date'), 401: REFUSED[401] },
      },
    },
    '/api/notifications/read': {
      post: {
        tags: ['Notifications'],
        summary: 'I have read all my notifications',
        responses: { 204: { description: 'Done' }, 401: REFUSED[401] },
      },
    },
    '/api/admin/users': {
      get: {
        tags: ['Administration'],
        summary: 'All the accounts (ADMIN)',
        parameters: [
          { name: 'role', in: 'query', schema: { type: 'string', enum: ANY_ROLE } },
          { name: 'search', in: 'query', schema: TEXT },
        ],
        responses: {
          200: {
            description: 'OK',
            content: { 'application/json': { schema: { type: 'array', items: schema('Account') } } },
          },
          ...REFUSED,
        },
      },
      post: {
        tags: ['Administration'],
        summary: 'Create an account with any role (ADMIN)',
        requestBody: body('NewAccount'),
        responses: {
          201: { description: 'Created', content: json('Account') },
          400: error('A field is not valid'),
          ...REFUSED,
        },
      },
    },
    '/api/admin/users/{id}/enabled': {
      patch: {
        tags: ['Administration'],
        summary: 'Block or unblock an account (ADMIN)',
        parameters: [ID],
        requestBody: body('Enabled'),
        responses: { 200: ok('Account'), ...REFUSED, 404: error('User not found') },
      },
    },
    '/api/admin/users/{id}/role': {
      put: {
        tags: ['Administration'],
        summary: 'Change the role of an account (ADMIN)',
        parameters: [ID],
        requestBody: body('Role'),
        responses: { 200: ok('Account'), ...REFUSED, 404: error('User not found') },
      },
    },
    '/api/admin/users/{id}': {
      delete: {
        tags: ['Administration'],
        summary: 'Delete an account that is already blocked (ADMIN)',
        parameters: [ID],
        responses: { 204: { description: 'Deleted' }, ...REFUSED, 409: error('The account is not blocked') },
      },
    },
  },
  components: {
    securitySchemes: { keycloak: { type: 'http', scheme: 'bearer', bearerFormat: 'JWT' } },
    schemas: {
      NewAccount: {
        type: 'object',
        required: ['username', 'firstName', 'lastName', 'email', 'password', 'role'],
        properties: {
          username: { type: 'string', example: 'lina.gharbi' },
          firstName: { type: 'string', example: 'Lina' },
          lastName: { type: 'string', example: 'Gharbi' },
          email: { type: 'string', example: 'lina@example.com' },
          password: { type: 'string', description: 'At least 8 characters, with a letter and a digit' },
          role: { type: 'string', enum: ANY_ROLE },
        },
      },
      Profile: { type: 'object', properties: { firstName: TEXT, lastName: TEXT, email: TEXT } },
      Role: { type: 'object', properties: { role: { type: 'string', enum: ANY_ROLE } } },
      Enabled: { type: 'object', properties: { enabled: { type: 'boolean' } } },
      Account: {
        type: 'object',
        properties: {
          id: { type: 'string', format: 'uuid' },
          username: TEXT,
          firstName: TEXT,
          lastName: TEXT,
          email: TEXT,
          role: { type: 'string', enum: ANY_ROLE },
          enabled: { type: 'boolean' },
        },
      },
      Notifications: {
        type: 'object',
        properties: {
          unread: { type: 'integer' },
          items: {
            type: 'array',
            items: {
              type: 'object',
              properties: {
                id: TEXT,
                icon: TEXT,
                title: { type: 'string', example: 'New application' },
                text: { type: 'string', example: 'Ahmed Candidat applied to Java Developer' },
                link: TEXT,
                read: { type: 'boolean' },
                createdAt: { type: 'string', format: 'date-time' },
              },
            },
          },
        },
      },
      Error: { type: 'object', properties: { status: { type: 'integer' }, message: TEXT, fields: { type: 'object' } } },
    },
  },
};
