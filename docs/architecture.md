# How the services work together

- [The life of a request](#the-life-of-a-request)
- [OpenFeign: 7 synchronous calls](#openfeign-7-synchronous-calls)
- [RabbitMQ: 4 asynchronous scenarios](#rabbitmq-4-asynchronous-scenarios)
- [OpenFeign or RabbitMQ?](#openfeign-or-rabbitmq)
- [Security](#security)
- [Databases](#databases)

## The life of a request

A candidate opens "My applications":

```mermaid
sequenceDiagram
    participant W as Website
    participant K as Keycloak
    participant G as API Gateway
    participant E as Eureka
    participant A as application-service
    W->>K: login (username, password)
    K-->>W: token (JWT) with the role CANDIDAT
    W->>G: GET /api/applications/me + token
    G->>G: is the token valid? (public keys of Keycloak)
    G->>E: where is application-service?
    E-->>G: address and port
    G->>A: same request, same token
    A->>A: checks the token again, and the role
    A-->>W: the applications of this candidate
```

At the start, each service asks the **Config Server** for its settings (port, database, RabbitMQ...), then registers in **Eureka**.
The gateway and OpenFeign use only names (`lb://application-service`), never an address.

## OpenFeign: 7 synchronous calls

The service needs the answer now, to decide. The token of the user is forwarded, so the other service checks the same rights.

| # | Caller → called | Endpoint | Why | Class |
|---|---|---|---|---|
| 1 | application → job | `GET /api/jobs/summaries` | Is the offer still open? Does it belong to this recruiter? | `RemoteJobOfferClient` |
| 2 | application → candidate | `GET /api/candidates/me/cvs/{id}/download` | Apply with a CV that is already in the dossier | `RemoteDossierCvClient` |
| 3 | job → candidate | `GET /api/candidates/me/skills` | Compare the skills of the candidate with those of the offers | `SkillMatchService` |
| 4 | training → candidate | `GET /api/candidates/me` | A candidate needs a dossier before they enroll | `RemoteCandidateDirectory` |
| 5 | training → job | `GET /api/jobs/matches` | Recommend the trainings that teach the missing skills | `RemoteMissingSkills` |
| 6 | reputation → job | `GET /api/recruiters/companies` | The company must exist before a review or a request for help | `CompanyDirectory` |
| 7 | reputation → candidate | `GET /api/candidates/names` | The candidate must exist before a recommendation | `CandidateDirectory` |

If the called service does not answer, the caller answers **503** with a clear message.

### Circuit breaker (Resilience4j)

Without it, each request would wait for a service that does not answer. The circuit breaker counts the failures and stops calling it for a moment.

| State | Meaning |
|---|---|
| **CLOSED** | Normal: the calls go through |
| **OPEN** | At least 5 calls, and half of them failed: no call for 20 seconds, the caller uses its plan B at once |
| **HALF-OPEN** | After 20 seconds, 2 calls are tried: they work = CLOSED, they fail = OPEN again |

- **Where:** `@CircuitBreaker(name = "...")` on each OpenFeign interface (package `client`). One circuit for each service called, 7 in total.
- **The rules:** `config-repo/application.yml`, part `resilience4j`. An answer 4xx (for example 404, no dossier yet) is not a failure.
- **Plan B:** the job offers are shown without "You match 2 of 3 skills"; a recommendation is saved without the name of the company;
  for the other calls, a clear message "try again later". The code is in the `catch` of the classes of the table above.
- **The test:** `job-service/.../client/CircuitBreakerTest`.

**To show it**, with Grafana open (http://localhost:3000, *Circuit breakers*):

1. Log in as `ahmed` and open *Job offers*: each offer says how many skills match.
2. `docker pause candidate-service`: it is frozen, it does not answer anymore.
3. Refresh the offers 6 times. They still open, without the skills. After about 15 seconds, `job-service → candidate-service` is **OPEN**.
4. `docker unpause candidate-service`. After 20 seconds: **HALF-OPEN**. Refresh the offers 3 times: **CLOSED**, and the skills are back.

If job-service also runs in Kubernetes, the requests are shared between the copies, and Grafana shows only the one of Docker Compose.
For this demo, first run `kubectl scale deployment job-service --replicas=0` and wait 30 seconds (then `--replicas=2` at the end).

**To show it:** log in as `ahmed` and open *Trainings*. The recommended trainings use two calls in a row: training → job (5), then
job → candidate (3). Stop job-service (`docker compose stop job-service`) and apply to an offer that is already open in the browser:
the message says that the job offers are not available. Then `docker compose start job-service`, and wait one minute.

## RabbitMQ: 4 asynchronous scenarios

The service announces that something happened and does not wait. All the events go to one topic exchange, `bureau.exchange`.
Each service has its own queue, so each one receives its own copy.

```mermaid
flowchart LR
    ms3["application-service"] -->|application.accepted| ex{{"bureau.exchange"}}
    ms4["training-service"] -->|certificate.issued| ex
    ms0["user-service"] -->|"user.updated, user.deleted"| ex
    ex -->|application.accepted| r5["reputation-service"]
    ex -->|certificate.issued| r1["candidate-service"]
    ms5["reputation-service"] -->|"complaint*, review.*, recommendation.*"| ex
    ms2["job-service"] -->|"job.offer.*, recruiter.*"| ex
    ex -->|"the decisions and the requests"| n0["user-service: notifications"]
    ex -->|"user.updated, user.deleted"| all["MS1, MS2, MS3, MS4, MS5"]
```

| # | Event | Sent by | Received by | Result |
|---|---|---|---|---|
| 1 | `application.accepted` | application | reputation | A follow-up is opened for the mediation agent |
| 2 | `certificate.issued` | training | candidate | The certificate appears in the dossier of the candidate |
| 3 | `user.updated` | user | MS1, MS2, MS3, MS4, MS5 | The new name is copied everywhere; the trainings of a blocked trainer are hidden |
| 4 | `user.deleted` | user | MS1, MS2, MS3, MS4, MS5 | Dossier and applications erased, offers closed, seats freed, trainings archived, no more cases for a deleted agent |
| 5 | `application.*`, `interview.*`, `job.offer.*`, `recruiter.*`, `training.*`, `complaint*`, `review.*`, `recommendation.*`... | application, job, training, reputation | user | A notification for the person concerned: candidate, recruiter, trainer, agent or admin (the bell of the website). [The whole list](../user-service/README.md#notifications-the-bell-of-the-website) |

**To show it:**

1. `sarah` accepts an application of `ahmed`. A few seconds later, `nadia` sees a new follow-up.
2. `mohamed` gives a certificate to `ahmed`. It appears in *My dossier*.
3. `ahmed` changes their name in *My profile*. `sarah` sees the new name in the received applications.
4. The admin blocks, then deletes a test account. Its applications disappear.
5. `ahmed` applies to an offer. A few seconds later, the bell of `sarah` shows a new notification.

The queues and the messages are visible on http://localhost:15672.

**No event is lost.** candidate-, application- and training-service first write the event in a table (`outbox_events`), in the same
transaction as the change, then a scheduled job sends it. If RabbitMQ is stopped, the event waits in the table.
**A message received twice changes nothing**: for example, an accepted application opens only one follow-up.
**A message that cannot be read** goes to a dead-letter queue in reputation-service.

Other events are published for future needs, nobody listens to them yet: `candidate.*` (profile and CV),
`job.offer.published`, `job.offer.closed`, `user.registered`.
The JSON of the events: [application](../application-service/EVENTS.md), [training](../training-service/EVENTS.md),
[reputation](../reputation-service/EVENTS.md), [user](../user-service/README.md).

## OpenFeign or RabbitMQ?

| | OpenFeign | RabbitMQ |
|---|---|---|
| Question | "I need an answer to continue" | "I tell the others what happened" |
| The other service is stopped | the user gets an error (503) | the message waits in the queue |
| Example | Is this offer open? | This application was accepted |

## Security

- **Keycloak** keeps the passwords and the roles: `CANDIDAT`, `RECRUTEUR`, `FORMATEUR`, `AGENT_MEDIATION`, `ADMIN`. The website uses
  the authorization code flow with PKCE, so it never sees the password.
- The **gateway** refuses a request without a valid token (401), except the public pages (offers, trainings, reviews of a company, check of a certificate).
- **Each service checks the token again**, then the role (`@PreAuthorize`), then the owner: a recruiter reads only the applications to their own offers (403 or 404).
- user-service creates the accounts with the Admin API of Keycloak. A visitor can choose only candidate, recruiter or trainer.

## Databases

One database per service: a service never reads the tables of another one, it asks with OpenFeign or listens to events.

| Service | Database | Tables created by |
|---|---|---|
| candidate, application, training | PostgreSQL `candidate_db`, `application_db`, `training_db` | Flyway (`src/main/resources/db/migration`) |
| job, reputation | PostgreSQL `job_db`, `reputation_db` | Hibernate (`ddl-auto: update`) |
| user | MongoDB `user_db` | the application |

The services share only one identifier: the id of the user in Keycloak.
