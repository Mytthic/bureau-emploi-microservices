# MS2 – Job Service

Manages **recruiters** and the **job offers** they publish.

**Owner:** _TBD_ (write your name here and in the main README)

## Your service at a glance

| | |
|---|---|
| Folder | `job-service/` |
| Name (`spring.application.name`, Eureka, Config Server file) | `job-service` |
| Port | **8082** (set in `config-repo/job-service.yml`) |
| Database | **`job_db`** on PostgreSQL localhost:5432 (already created by Docker) |
| Java package | `tn.bureauemploi.jobservice` |
| Main class | `JobServiceApplication` |
| Gateway paths routed to you | see below |
| Through the gateway | `http://localhost:8080/...` |
| Directly (debug only) | `http://localhost:8082/...` |

Paths the gateway sends to your service (`config-repo/api-gateway.yml`):

- `/api/recruiters/**`
- `/api/jobs/**`
- `/api/categories/**`

Public without a token (rule in the gateway `SecurityConfig`):

- `GET /api/jobs/**` (anyone can browse published jobs, no login needed)
- `GET /api/categories/**` (categories are shown in public search)

Every other path needs a valid token. `/api/admin/**` is reserved for `ADMIN`.

Suggested roles for your endpoints: RECRUTEUR (create/edit own jobs), CANDIDAT (read), ADMIN.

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
| MS0 test-service (template) | 8089 | |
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

Clients: `frontend` (public, for Angular/React) and `api-gateway` (secret `api-gateway-dev-secret`, used by Postman to get tokens). New users who register get `CANDIDAT` automatically.

**Shared versions** (use exactly these in your `pom.xml`): Spring Boot **3.5.16**, Spring Cloud **2025.0.3**, Java **17**, groupId `tn.bureauemploi`.

## 3. Start the shared services (every time you work)

In IntelliJ, right-click each `pom.xml` → **Add as Maven Project** (first time only). Then start **in this order**, waiting for `Started ...` in the console each time:

1. Docker containers (`docker compose up -d keycloak rabbitmq mongodb pgadmin` in `docker/`)
2. `discovery-server` → `DiscoveryServerApplication` (8761)
3. `config-server` → `ConfigServerApplication` (8888)
4. `api-gateway` → `ApiGatewayApplication` (8080)
5. your service

> IntelliJ error *"release version 17 not supported"* / language level: **File → Project Structure → Project**: SDK = 17, Language level = 17. Then **Settings → Build → Compiler → Java Compiler**: target bytecode 17.

## 4. How MS0 (test-service) works, and why you copy it

`test-service` is a tiny working service that proves the chain **Keycloak → Gateway → Eureka → service**. Run it and call it once to see that your setup works:

1. Postman → **Import** → `docs/postman/bureau-emploi.postman_collection.json`
2. Send **1. Keycloak tokens → Token ahmed** (the token is saved automatically)
3. Send **Whole chain test → GET /api/test/hello** → `"Hello ahmed, the whole chain works!"`

It already contains everything a service needs: Eureka registration, config from the Config Server, JWT validation and Keycloak roles. **You start your service by copying it.**

## 5. Create job-service from the template

1. **Copy** the content of `test-service/` into `job-service/`, **except** `target/` and `README.md` (keep this guide!).
2. **`pom.xml`**: change
   - `<artifactId>test-service</artifactId>` → `<artifactId>job-service</artifactId>`
   - `<name>` and `<description>`
   - add the database dependencies:

   ```xml
   <!-- JPA / Hibernate: map Java classes (@Entity) to tables -->
   <dependency>
       <groupId>org.springframework.boot</groupId>
       <artifactId>spring-boot-starter-data-jpa</artifactId>
   </dependency>
   <!-- PostgreSQL driver -->
   <dependency>
       <groupId>org.postgresql</groupId>
       <artifactId>postgresql</artifactId>
       <scope>runtime</scope>
   </dependency>
   <!-- Validation: @NotBlank, @Email... on your DTOs -->
   <dependency>
       <groupId>org.springframework.boot</groupId>
       <artifactId>spring-boot-starter-validation</artifactId>
   </dependency>
   <!-- H2: small in-memory database, used ONLY by the tests (so `mvnw package` works without Postgres) -->
   <dependency>
       <groupId>com.h2database</groupId>
       <artifactId>h2</artifactId>
       <scope>test</scope>
   </dependency>
   <!-- Optional: Lombok (@Getter, @Setter...) -->
   <dependency>
       <groupId>org.projectlombok</groupId>
       <artifactId>lombok</artifactId>
       <optional>true</optional>
   </dependency>
   ```

3. **Package**: in IntelliJ, right-click `tn.bureauemploi.testservice` → **Refactor → Rename** → `jobservice` (same in `src/test`). Rename `TestServiceApplication` → `JobServiceApplication`.
4. **Delete** `web/HelloController.java` (or keep it a moment to test).
5. **`src/main/resources/application.yml`**: change only the name:

   ```yaml
   spring:
     application:
       name: job-service
     config:
       import: configserver:http://localhost:8888
   ```

6. **`src/test/resources/application.yml`**: change the name too (`name: job-service`). Nothing else: thanks to the H2 test dependency, tests use an in-memory database instead of Postgres.

7. **Nothing to do in `config-repo`**: `config-repo/job-service.yml` already sets port 8082 and `job_db`. Shared settings (Eureka, RabbitMQ, Keycloak, JPA `ddl-auto: update`, `show-sql: true`) come from `config-repo/application.yml`.
8. In IntelliJ: right-click `job-service/pom.xml` → **Add as Maven Project**, then run `JobServiceApplication`.

**Check it works:**
- http://localhost:8761 shows `JOB-SERVICE` as UP (wait ~30 s)
- http://localhost:8082/actuator/health → `{"status":"UP"}`
- After you add an `@Entity`, its table appears in `job_db` (pgAdmin)

## 6. Suggested code structure

```
src/main/java/tn/bureauemploi/jobservice/
├── JobServiceApplication.java
├── entity/        @Entity classes (tables)               e.g. Job.java
├── repository/    interfaces extends JpaRepository       e.g. JobRepository.java
├── dto/           what the API receives / returns        e.g. JobRequest.java, JobResponse.java
├── service/       business logic (@Service)              e.g. JobService.java
├── web/           REST controllers (@RestController)     e.g. JobController.java
├── client/        OpenFeign clients to other services
├── messaging/     RabbitMQ publishers / listeners
└── security/      SecurityConfig + KeycloakRoleConverter (copied, don't change)
```

Minimal example:

```java
@Entity
public class Job {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String ownerId;   // Keycloak user id (jwt.getSubject())
    // ... your fields, getters/setters
}

public interface JobRepository extends JpaRepository<Job, Long> {}

@RestController
@RequestMapping("/api/jobs")
public class JobController {
    private final JobRepository repo;
    public JobController(JobRepository repo) { this.repo = repo; }

    @GetMapping
    public List<Job> all() { return repo.findAll(); }
}
```

## Security: who is the user, which role?

The gateway checks the token first, then forwards the header `Authorization: Bearer <token>` to your service, and your service checks it again (`SecurityConfig`, copied from test-service). Keycloak roles become Spring roles: `CANDIDAT` → `ROLE_CANDIDAT`.

```java
// Only some roles can call a method (works thanks to @EnableMethodSecurity)
@PreAuthorize("hasRole('ADMIN')")
@DeleteMapping("/{id}")
public void delete(@PathVariable Long id) { ... }

@PreAuthorize("hasAnyRole('RECRUTEUR','ADMIN')")
@PostMapping
public Job create(@RequestBody Job body) { ... }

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

## Who you talk to

application-service will call you to check that a job exists before a candidate applies. Keep a simple `GET /api/jobs/{id}`.

## Talking to other services

**Synchronous (OpenFeign)**: you need an answer now (e.g. "does this job exist?").

Add to `pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-openfeign</artifactId>
</dependency>
```

Add `@EnableFeignClients` on your `...Application` class, then:

```java
// "job-service" = the name in Eureka. No URL, no port: Eureka finds it.
@FeignClient(name = "job-service")
public interface JobClient {
    @GetMapping("/api/jobs/{id}")
    JobDto getJob(@PathVariable Long id);
}
```

Pass the user's token along, otherwise the other service answers 401:

```java
@Configuration
public class FeignTokenRelayConfig {
    @Bean
    public RequestInterceptor bearerTokenRelay() {
        return template -> {
            var attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                String auth = attrs.getRequest().getHeader("Authorization");
                if (auth != null) template.header("Authorization", auth);
            }
        };
    }
}
```

**Asynchronous (RabbitMQ)**: you announce something happened and don't wait (e.g. "application created"). Connection settings are already in `config-repo/application.yml`.

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-amqp</artifactId>
</dependency>
```

```java
// Publish
rabbitTemplate.convertAndSend("bureau.exchange", "application.created", event);

// Listen (in another service)
@RabbitListener(queues = "application.created.queue")
public void onApplicationCreated(ApplicationCreatedEvent event) { ... }
```

Agree with the team on exchange, routing-key and event names, and write them in `docs/`. Add a `Jackson2JsonMessageConverter` bean so events are sent as JSON.

## Testing your endpoints

- **Postman**: get a token (folder *1. Keycloak tokens*), then call `http://localhost:8080/api/recruiters` with *Bearer Token* = `{{token}}`. The collection already has a request for each of your paths (folder *3. Gateway - routes*).
- **Debug directly** on `http://localhost:8082`: still needs the token.
- **pgAdmin**: check rows in `job_db`.
- Add your own requests to the Postman collection and commit it, so the team can test your service.

## Job workflow and pgAdmin

| Page | Who | What |
|---|---|---|
| `/jobs`, `/jobs/{id}` | everyone | Search the open offers, read one offer. A candidate applies from here and sees how many of the required skills they have |
| `/jobs/mine`, `/jobs/new`, `/jobs/{id}/edit` | RECRUTEUR | Their offers, the reason of a refusal, the number of applications |
| `/jobs/review` | ADMIN | Offers and companies to check, categories |

The company profile is on the page "My profile" (`/account/profile`). The workflow is:

1. A recruiter saves a company profile. An administrator verifies it, or rejects it with a reason. If the name or the registration number of a verified company changes, or a rejected profile is corrected, it is "Pending" again.
2. A verified recruiter creates or edits a draft, then submits it for review.
3. An administrator approves the pending offer, or rejects it with a reason. Editing a rejected offer makes it a draft again; a draft or a rejected offer can be deleted.
4. The recruiter publishes an approved offer or closes a published offer. Public search shows only published offers whose deadline has not passed and whose company is verified and not blocked (`JobOffer.acceptsApplications()`).
5. At the start and then every hour, the published offers whose deadline has passed become `EXPIRED` (`OfferExpiry`).

The service exposes `GET /api/jobs/mine` for a recruiter's offers, `GET /api/jobs/pending` and `GET /api/recruiters/pending` for administrator queues, and `GET/POST /api/categories` for listing and administering categories. `GET /api/recruiters/companies` (public) gives the verified companies (recruiter's Keycloak id, name, sector): reputation-service calls it with OpenFeign and the frontend uses it to show names instead of ids. `GET /api/jobs/summaries?ids=...` gives any logged-in user the title, the company, the owner (Keycloak id) and `open` (candidates can apply) of these offers: application-service calls it with OpenFeign before accepting an application, and the frontend uses it to show titles instead of ids. `GET /api/jobs/matches` (CANDIDAT) compares the required skills of the open offers with the skills of the candidate: job-service asks candidate-service with OpenFeign (`CandidateClient`). Categories are seeded on service startup; the administrator can add more from the page.

The `job_db` database is created by `docker/postgres/init-databases.sql`. Hibernate creates or updates the service tables when `job-service` connects to that database. To inspect them:

1. Start Docker Compose from `docker/`, then start the Config Server, Eureka, and `job-service`.
2. Open pgAdmin at `http://localhost:5050`. Sign in with `PGADMIN_EMAIL` / `PGADMIN_PASSWORD` from `docker/.env`.
3. Register a server with host `postgres` (when pgAdmin runs in Compose), port `5432`, maintenance database `postgres`, and the PostgreSQL credentials from `docker/.env`.
4. Expand **Databases → job_db → Schemas → public → Tables**. The service tables are `job_categories`, `recruiters`, `job_offers`, `required_skills`, and `job_offer_history`.

The schema is managed by this service; do not create a second hand-maintained copy of the entity tables in pgAdmin. Use the UI or the service API for data changes.

## Git workflow

```powershell
git checkout main
git pull
git checkout -b feature/job-service-<what-you-do>
# ... work, then
git add job-service
git commit -m "job-service: <what you did>"
git push -u origin feature/job-service-<what-you-do>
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
| `Port 8082 was already in use` | Another run of your service is still open: stop it in IntelliJ |
| Changed `api-gateway.yml` but nothing changed | Restart the gateway |
