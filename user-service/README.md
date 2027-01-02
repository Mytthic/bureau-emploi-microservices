# MS0 – user-service (the accounts)

Sign up, "My profile", and the administration of the users. It is written in **Node.js** (Express) with **MongoDB**,
to show that a microservice of another technology works with the Spring ones.

| | |
|---|---|
| Name / Eureka | `user-service` |
| Port | 8089 (`config-repo/user-service.yml`) |
| Database | MongoDB, `user_db`, collections `users` and `notifications` |
| Gateway paths | `/api/users/**`, `/api/notifications/**` and `/api/admin/users/**` |

## Run it

```bash
cd user-service
npm install                # first time only
npm run setup-keycloak     # once per computer, if the Keycloak realm already existed
npm start
```

Before it: Docker (`docker compose up -d keycloak rabbitmq mongodb pgadmin` in `docker/`, it now starts MongoDB too), then `discovery-server` and `config-server`.
Tests (nothing needs to run): `npm test`.

## Endpoints

To try them: http://localhost:8080/swagger-ui.html, *MS0 - Accounts* (described in `src/openapi.js`).

| Method | Path | Who | What |
|---|---|---|---|
| POST | `/api/users/register` | everyone | sign up as `CANDIDAT`, `RECRUTEUR` or `FORMATEUR` |
| GET / PUT | `/api/users/me` | logged in | my account; change my name and email |
| POST | `/api/users/me/deactivate` | logged in, not ADMIN | close my account (the admin can activate it again) |
| GET | `/api/notifications` | logged in | my 20 latest notifications, and how many are new |
| POST | `/api/notifications/read` | logged in | I have read them all |
| DELETE | `/api/notifications?until=` | logged in | clear my notifications (the button *Clear all*), up to this date |
| GET | `/api/admin/users?role=&search=` | ADMIN | all the accounts |
| POST | `/api/admin/users` | ADMIN | create an account with any role, and a first password to change |
| PATCH | `/api/admin/users/{id}/enabled` | ADMIN | block or unblock |
| PUT | `/api/admin/users/{id}/role` | ADMIN | change the role |
| DELETE | `/api/admin/users/{id}` | ADMIN | delete for ever, only if the account is already blocked |

## Notifications (the bell of the website)

The other services do not call user-service: it listens to their events (queue `user.notifications.queue`), and saves
one notification for each user in MongoDB. The rules are in `src/notifications.js`. The website asks for them every 15 seconds.

| Who | What they are told | Events |
|---|---|---|
| **Candidate** | each step of an application, a warning of the admin | `application.under-review`, `.shortlisted`, `.interviewing`, `.accepted`, `.rejected`, `.warned` |
| | an interview: planned, moved, cancelled by the recruiter | `interview.scheduled`, `.rescheduled`, `.cancelled` |
| | a training: session changed, started or cancelled, result, certificate | `training.session-changed`, `.session-started`, `.session-cancelled`, `.completed`, `certificate.issued` |
| | a request for help: read, refused, accepted, result | `complaint-request.taken`, `.rejected`, `complaint.opened`, `.resolved`, `.escalated` |
| | the hire is confirmed; the decision about a review or a recommendation | `follow-up.confirmed`, `review.*`, `recommendation.*` |
| **Recruiter** | a new, withdrawn or deleted application | `application.submitted`, `.withdrawn`, `.deleted` |
| | the answer of the candidate about an interview | `interview.confirmed`, `.reschedule-requested`, `.cancelled` |
| | the decision of the admin, an expired offer | `recruiter.verified`, `.rejected`, `job.offer.approved`, `.rejected`, `.expired` |
| | a review about the company, the decision about a contested one, a recommendation they wrote | `review.published`, `.kept`, `.removed`, `recommendation.*` |
| **Trainer** | the decision of the admin | `training.approved`, `.rejected`, `.archived` |
| | a candidate enrolls or cancels, a session given by another trainer | `training.enrollment-created`, `.enrollment-cancelled`, `.session-assigned` |
| | the admin deactivates or activates the profile | `trainer.deactivated`, `.activated` |
| **Mediation agent** | a hire to confirm, a request for help | `application.accepted`, `complaint-request.submitted` |
| | a review or a recommendation to check, or contested | `review.submitted`, `.disputed`, `recommendation.submitted`, `.disputed` |
| | the cases of another agent; the admin deactivates or activates the profile | `agent.cases-received`, `.deactivated`, `.activated` |
| **Admin** | a company to verify, an offer or a training to approve | `recruiter.submitted`, `job.offer.submitted`, `training.submitted` |

Three rules: nobody is told what they have just done themselves; each notification opens the page where the person can act;
a confidential event has no detail (a company never learns who wrote a review, and is not told that a complaint was opened).
With `user.deleted`, the notifications of the account are erased.

If user-service is stopped, the messages wait in the queue. If an event arrives twice, it is saved only once.

## Who stores what

- **Keycloak** decides who can log in. It keeps the passwords (hashed) and the roles. user-service never stores a password.
- **MongoDB** keeps a copy of each account with its history (who blocked it, when...). One document = one account, with
  its history inside. That is why a document database fits here. If Keycloak is stopped, the admin still sees the list.
- Every change goes to Keycloak first, then to MongoDB, then an event is sent.
- The profile of the work (company, specialty, dossier...) stays in the service of the role: MS1, MS2, MS4 or MS5.

A blocked user cannot log in again. A page already open can work until its token ends (30 minutes at most).

## How it works with the Spring services

| Need | In Spring | Here |
|---|---|---|
| Configuration | `spring.config.import` | `src/config.js`: HTTP call to the Config Server |
| Eureka | `@EnableDiscoveryClient` | `src/eureka.js`: register, then a heartbeat every 30 s |
| Token | `SecurityConfig` | `src/auth.js`: checks the signature with the public keys of Keycloak |
| RabbitMQ: send | `RabbitTemplate` | `src/events.js` |
| RabbitMQ: receive | `@RabbitListener` | `src/notifications.consumer.js` |

`src/keycloak.js` calls the Admin REST API of Keycloak with the client `user-service`, which can manage the users of our realm only.

## Events (exchange `bureau.exchange`)

`user.registered` (new account), `user.updated` (name, email, role or status changed) and `user.deleted`:

```json
{ "userId": "uuid (Keycloak id)", "username": "ahmed", "firstName": "Ahmed", "lastName": "Ben Ali",
  "email": "ahmed@example.com", "role": "CANDIDAT", "enabled": true, "occurredAt": "2026-12-29T18:00:00.000Z" }
```

`user.updated` is received by MS1, MS2, MS3, MS4 and MS5: they copy the new name in the profile they keep, so a name is
changed in one place only. Queues: `candidate.user-updated.queue`, `job.user-updated.queue`, `application.user-updated.queue`,
`training.user-updated.queue`, `reputation.user-updated.queue`.

`user.deleted` is received by MS1 (`candidate.user-deleted.queue`): the dossier of the candidate is erased, CV files
included. It is also received by MS2 (`job.user-deleted.queue`): the published offers of a deleted recruiter are closed. MS3 (`application.user-deleted.queue`) erases the applications of a deleted
candidate, with the CVs that were sent. MS4 (`training.user-deleted.queue`) frees the seats of a deleted candidate,
cancels the sessions of a deleted trainer and archives the trainings. MS5 (`reputation.user-deleted.queue`) stops giving
cases to a deleted agent, and the admin can give the open ones to another agent. The company, the reviews and the certificates stay in the other services: they
are the history of other people too.

| Problem | Solution |
|---|---|
| `Keycloak refused the client user-service` | run `npm run setup-keycloak` |
| 503 just after the start | the gateway does not see it in Eureka yet, wait 30 s |
| `user-service cannot start` | start Docker and the Config Server first |
