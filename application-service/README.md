# MS3 – Application Service

Manages **applications** (a candidate applies to a job) and **interviews**.

**Owner:** Emna Zaidi

## Your service at a glance

| | |
|---|---|
| Folder | `application-service/` |
| Name (`spring.application.name`, Eureka, Config Server file) | `application-service` |
| Port | **8083** (set in `config-repo/application-service.yml`) |
| Database | **`application_db`** on PostgreSQL localhost:5432 (already created by Docker) |
| Java package | `tn.bureauemploi.applicationservice` |
| Main class | `ApplicationServiceApplication` |
| Gateway paths routed to you | see below |
| Through the gateway | `http://localhost:8080/...` |
| Directly (debug only) | `http://localhost:8083/...` |

Paths the gateway sends to your service (`config-repo/api-gateway.yml`):

- `/api/applications/**`
- `/api/interviews/**`

Public without a token (rule in the gateway `SecurityConfig`):

- none: every endpoint needs a token

Every other path needs a valid token. `/api/admin/**` is reserved for `ADMIN`.

Roles: CANDIDAT (apply, see own applications), RECRUTEUR (see applications to own jobs, plan interviews), ADMIN.

## The rules

| Rule | Where |
|---|---|
| One application per candidate and offer, only while the offer is open (asked to MS2 with OpenFeign) | `ApplicationService.submit` |
| The CV is a PDF: a new file, or a CV of "My dossier" (read in MS1 with OpenFeign, then copied here) | `CvFileService` |
| The candidate can edit or **delete** it until the recruiter opens it, or to answer a warning. After that: **withdraw** (the recruiter keeps a trace) | `ApplicationService.delete`, `withdraw` |
| Refusing needs a reason, which the candidate reads | `ApplicationService.updateStatus` |
| The recruiter sees all the applications to their offers, the refused and withdrawn ones too, except those with an admin warning | `ApplicationService.findReceived` |
| An interview is in the next 6 months, and never at the same time as another one of the recruiter or the candidate | `InterviewService.requireFree` |
| An interview is "done" only after it has started. One evaluation per interview, frozen after the decision | `InterviewService.complete`, `evaluate` |
| A candidate changes their name: the name kept here follows. Their account is deleted: their applications are erased | `UserListener` |

`GET /api/interviews/me` gives all the interviews of the logged-in candidate or recruiter ("My interviews" page).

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
public JobApplication create(@RequestBody JobApplication body) { ... }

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

- **job-service** with OpenFeign (`client/RemoteJobOfferClient`, `GET /api/jobs/summaries`): is the offer open before a candidate applies, and does it belong to the recruiter before every recruiter action. If job-service is down: 503. `ms3.job-service.mode` in `config-repo/application-service.yml` is `remote`; `static` runs MS3 without job-service (the tests use it).
- **candidate-service** with OpenFeign (`client/RemoteDossierCvClient`): read a CV of the dossier when the candidate applies with it.
- **reputation-service** with RabbitMQ: an event at every status change (see [EVENTS.md](EVENTS.md)). An accepted application opens a follow-up there.

The whole picture, with scenarios to try: [docs/architecture.md](../docs/architecture.md).

## Testing your endpoints

- **Swagger**: http://localhost:8080/swagger-ui.html (all the services) or http://localhost:8083/swagger-ui.html. Click **Authorize** and paste a token.
- **Postman**: import `docs/postman/bureau-emploi.postman_collection.json`, then right-click it → **Run**. To send one request alone, first log in with the folder *1. Log in*.
- **Debug directly** on `http://localhost:8083`: still needs the token.
- **pgAdmin**: check rows in `application_db`.
- Add your own requests to the Postman collection and commit it, so the team can test your service.

## Git workflow

```powershell
git checkout main
git pull
git checkout -b feature/application-service-<what-you-do>
# ... work, then
git add application-service
git commit -m "application-service: <what you did>"
git push -u origin feature/application-service-<what-you-do>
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
| `Port 8083 was already in use` | Another run of your service is still open: stop it in IntelliJ |
| Changed `api-gateway.yml` but nothing changed | Restart the gateway |
