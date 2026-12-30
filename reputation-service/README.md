# MS5 – Reputation Service

Manages **reviews**, **recommendations**, **follow-ups**, **complaint requests**, **complaints**, **mediation** and mediation **agents**.

**Owner:** Mohamed Aziz Abidi

## What MS5 does (implemented)

| Feature | Main paths | Who |
|---|---|---|
| Mediation agents (Nadia's profile) | `/api/agents` | AGENT_MEDIATION, ADMIN |
| Company reviews: write, moderate, dispute, recruiter reply | `/api/reviews` | CANDIDAT writes, AGENT_MEDIATION moderates, RECRUTEUR disputes/replies |
| Candidate recommendations: write, moderate, dispute | `/api/recommendations` | CANDIDAT / RECRUTEUR write, AGENT_MEDIATION moderates, the candidate disputes |
| Complaint requests → official complaints → mediation actions | `/api/complaint-requests`, `/api/complaints` | CANDIDAT files, AGENT_MEDIATION handles, ADMIN reads |
| Follow-ups after hiring | `/api/follow-ups` | AGENT_MEDIATION (also created by the `application.accepted` event) |
| Nadia's dashboard (what is waiting for her) | `GET /api/mediation/dashboard` | AGENT_MEDIATION |
| OpenFeign | calls job-service (`GET /api/recruiters/companies`) to check that a company exists before saving a review or a request for help. job-service stopped: answer 503 | see `client/CompanyDirectory.java` |
| OpenFeign | calls candidate-service (`GET /api/candidates/names`) to check that a candidate exists before saving a recommendation. candidate-service stopped: answer 503 | see `client/CandidateDirectory.java` |
| RabbitMQ | listens `application.accepted`, `user.updated` and `user.deleted`, publishes `complaint.opened` | see [EVENTS.md](EVENTS.md) |

- Design decisions, tables, statuses and the full endpoint list: [DESIGN.md](DESIGN.md)
- Events contract (RabbitMQ): [EVENTS.md](EVENTS.md)
- Postman tests (one folder per step, all with automatic tests): [postman/reputation-service.postman_collection.json](postman/reputation-service.postman_collection.json). Import it, then right-click the collection → **Run**.
- API contract (OpenAPI): http://localhost:8085/swagger-ui.html (JSON: http://localhost:8085/v3/api-docs). Click **Authorize** and paste a Keycloak token to try the endpoints.
- Automatic tests: `mvnw test` (H2 in memory, no Docker needed).

## Your service at a glance

| | |
|---|---|
| Folder | `reputation-service/` |
| Name (`spring.application.name`, Eureka, Config Server file) | `reputation-service` |
| Port | **8085** (set in `config-repo/reputation-service.yml`) |
| Database | **`reputation_db`** on PostgreSQL localhost:5432 (already created by Docker) |
| Java package | `tn.bureauemploi.reputationservice` |
| Main class | `ReputationServiceApplication` |
| Gateway paths routed to you | see below |
| Through the gateway | `http://localhost:8080/...` |
| Directly (debug only) | `http://localhost:8085/...` |

Paths the gateway sends to your service (`config-repo/api-gateway.yml`):

- `/api/reviews/**`
- `/api/recommendations/**`
- `/api/follow-ups/**`
- `/api/complaint-requests/**`
- `/api/complaints/**`
- `/api/mediation/**`
- `/api/agents/**`

Public without a token (rule in the gateway `SecurityConfig`):

- `GET /api/reviews/company/{recruiterId}`: the published reviews of a company, without the author
- `GET /api/reviews/ratings`: the average rating of each company, shown on the job offers

Public only when you call the service directly on 8085 (not through the gateway): `/actuator/health`, `/swagger-ui.html`, `/v3/api-docs`.

Every other path needs a valid token. `/api/admin/**` is reserved for `ADMIN`.

Roles: CANDIDAT / RECRUTEUR (write reviews, file complaints), AGENT_MEDIATION (handle complaints and mediation), ADMIN.

> Your controllers **must** use these path prefixes, otherwise the gateway won't route to you. Need a new prefix? Add it to your route in `config-repo/api-gateway.yml` and restart the gateway.

## 1. Set up your PC (one time)

Install these (versions used by the team):

| Tool | Version | Check with |
|---|---|---|
| JDK | **17** | `java -version` |
| Maven | 3.9+ (optional, every project has `mvnw`) | `mvn -v` |
| Git | any recent | `git --version` |
| Docker Desktop | with WSL 2 | `docker compose version` |
| IntelliJ IDEA | any recent | |
| Postman | any recent | |

Then:

```powershell
git clone https://github.com/Mytthic/bureau-emploi-microservices.git
cd bureau-emploi-microservices\docker
copy .env.example .env
```

`.env.example` already contains the team's dev passwords (`postgres_dev`, `rabbit_dev`, `keycloak_dev`, `pgadmin_dev`), the same values used by default in `config-repo`. Keep them.

> If you change them in `.env`, your service won't connect to Postgres/RabbitMQ unless you also set the same values as environment variables (`POSTGRES_PASSWORD`, `RABBITMQ_PASSWORD`) in your IntelliJ run configuration. Change them before the very first `docker compose up`, the passwords are only applied when the containers are created.

Start the infrastructure (Postgres, RabbitMQ, Keycloak, pgAdmin):

```powershell
docker compose up -d keycloak rabbitmq mongodb pgadmin
docker compose ps        # wait until everything is "healthy"
```

> **Port 8080 already used?** Find who uses it: `netstat -ano | findstr :8080`, then look up the PID in Task Manager (Details tab). Common culprits: **Apache Tomcat** or **Oracle Database (TNSLSNR.exe)**. Open `services.msc`, stop that service and set its startup type to *Manual* (for Oracle: `OracleXETNSListener` / `OracleServiceXE`).

## 2. Everything you need to know (ports, URLs, logins)

| What | URL / port | Login |
|---|---|---|
| API Gateway (the frontend and Postman call this) | http://localhost:8080 | Keycloak token |
| Eureka dashboard | http://localhost:8761 | none |
| Config Server | http://localhost:8888/{service-name}/default | none |
| Keycloak admin console | http://localhost:8180 | `admin` / `keycloak_dev` |
| RabbitMQ UI | http://localhost:15672 | `admin` / `rabbit_dev` |
| pgAdmin | http://localhost:5050 | `admin@example.com` / `pgadmin_dev` |
| PostgreSQL | localhost:5432 (host `postgres` from pgAdmin) | `postgres` / `postgres_dev` |
| MS0 user-service (Node.js) | 8089 | MongoDB, DB `user_db` |
| MS1 candidate-service | 8081 | DB `candidate_db` |
| MS2 job-service | 8082 | DB `job_db` |
| MS3 application-service | 8083 | DB `application_db` |
| MS4 training-service | 8084 | DB `training_db` |
| MS5 reputation-service | 8085 | DB `reputation_db` |

**Keycloak** (realm `bureau-emploi`, issuer `http://localhost:8180/realms/bureau-emploi`):

| Test user | Password | Role |
|---|---|---|
| ahmed | ahmed123 | CANDIDAT |
| sarah | sarah123 | RECRUTEUR |
| mohamed | mohamed123 | FORMATEUR |
| nadia | nadia123 | AGENT_MEDIATION |
| admin | admin123 | ADMIN |

Clients: `frontend` (public, for the website) and `api-gateway` (secret `api-gateway-dev-secret`, used by Postman to get tokens). New users who register get `CANDIDAT` automatically.

**Shared versions** (use exactly these in your `pom.xml`): Spring Boot **3.5.16**, Spring Cloud **2025.0.3**, Java **17**, groupId `tn.bureauemploi`.

## 3. Start the shared services (every time you work)

In IntelliJ, right-click each `pom.xml` → **Add as Maven Project** (first time only). Then start **in this order**, waiting for `Started ...` in the console each time:

1. Docker containers (`docker compose up -d keycloak rabbitmq mongodb pgadmin` in `docker/`)
2. `discovery-server` → `DiscoveryServerApplication` (8761)
3. `config-server` → `ConfigServerApplication` (8888)
4. `api-gateway` → `ApiGatewayApplication` (8080)
5. your service

> IntelliJ error *"release version 17 not supported"* / language level: **File → Project Structure → Project**: SDK = 17, Language level = 17. Then **Settings → Build → Compiler → Java Compiler**: target bytecode 17.

## Security: who is the user, which role?

The gateway checks the token first, then forwards the header `Authorization: Bearer <token>` to your service, and your service checks it again (`SecurityConfig`). Keycloak roles become Spring roles: `CANDIDAT` → `ROLE_CANDIDAT`.

```java
// Only some roles can call a method (works thanks to @EnableMethodSecurity)
@PreAuthorize("hasRole('ADMIN')")
@DeleteMapping("/{id}")
public void delete(@PathVariable Long id) { ... }

@PreAuthorize("hasAnyRole('RECRUTEUR','ADMIN')")
@PostMapping
public Review create(@RequestBody Review body) { ... }

// Who is calling? Read it from the token
@GetMapping("/me")
public Map<String, Object> me(@AuthenticationPrincipal Jwt jwt) {
    String keycloakId = jwt.getSubject();                 // unique user id (UUID)
    String username   = jwt.getClaimAsString("preferred_username"); // e.g. "ahmed"
    String email      = jwt.getClaimAsString("email");
    return Map.of("id", keycloakId, "username", username, "email", email);
}
```

> Store `jwt.getSubject()` (the Keycloak user id) in your tables to link data to a user, e.g. `ownerId`.

## How it works with the other services

**OpenFeign:** it calls job-service (`CompanyDirectory`: does the company exist?) and candidate-service (`CandidateDirectory`: does the
candidate exist?). If one of them is stopped: 503.

**RabbitMQ:** it receives `application.accepted` (opens a follow-up), `user.updated` and `user.deleted`, and publishes `complaint.opened`.
See [EVENTS.md](EVENTS.md).

The whole picture, with scenarios to try: [docs/architecture.md](../docs/architecture.md).

## Testing your endpoints

- **Swagger**: http://localhost:8080/swagger-ui.html (all the services) or http://localhost:8085/swagger-ui.html. Click **Authorize** and paste a token.
- **Postman**: import `docs/postman/bureau-emploi.postman_collection.json`, then right-click it → **Run**. To send one request alone, first log in with the folder *1. Log in*.
- **Debug directly** on `http://localhost:8085`: still needs the token.
- **pgAdmin**: check rows in `reputation_db`.
- Add your own requests to the Postman collection and commit it, so the team can test your service.

## Git workflow

```powershell
git checkout main
git pull
git checkout -b feature/reputation-service-<what-you-do>
# ... work, then
git add reputation-service
git commit -m "reputation-service: <what you did>"
git push -u origin feature/reputation-service-<what-you-do>
```

Open a **pull request** into `main` on GitHub; a teammate reviews before merging. Only change files outside your folder (gateway routes, `config-repo`, Postman) after telling the team.

## Problems you may hit

| Symptom | Fix |
|---|---|
| `Unable to load config data from 'configserver:...'` | Start the Config Server first (8888) |
| Gateway port 8080 busy / gateway won't start | See the *Port 8080 already used?* note in section 1 |
| Gateway returns **503** | Your service isn't UP in Eureka yet: wait 30 s, check http://localhost:8761 |
| **401** | No token / expired token (30 min): get a new one in Postman |
| **403** | Your user doesn't have the role: use another test user |
| **404** through the gateway | Your controller path doesn't start with one of your prefixes |
| `Connection refused` to Postgres / `password authentication failed` | `docker compose ps` in `docker/`; check `.env` uses `postgres_dev` (if you changed it after the first start: `docker compose down -v` then `up -d`, this wipes local data) |
| `Port 8085 was already in use` | Another run of your service is still open: stop it in IntelliJ |
| Changed `api-gateway.yml` but nothing changed | Restart the gateway |
