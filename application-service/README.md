# MS3 – Application Service

Manages **applications** (a candidate applies to a job) and **interviews**.

**Owner:** _TBD_ (write your name here and in the main README)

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

Suggested roles for your endpoints: CANDIDAT (apply, see own applications), RECRUTEUR (see applications to own jobs, plan interviews), ADMIN.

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

## 5. Create application-service from the template

1. **Copy** the content of `test-service/` into `application-service/`, **except** `target/` and `README.md` (keep this guide!).
2. **`pom.xml`**: change
   - `<artifactId>test-service</artifactId>` → `<artifactId>application-service</artifactId>`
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

3. **Package**: in IntelliJ, right-click `tn.bureauemploi.testservice` → **Refactor → Rename** → `applicationservice` (same in `src/test`). Rename `TestServiceApplication` → `ApplicationServiceApplication`.
4. **Delete** `web/HelloController.java` (or keep it a moment to test).
5. **`src/main/resources/application.yml`**: change only the name:

   ```yaml
   spring:
     application:
       name: application-service
     config:
       import: configserver:http://localhost:8888
   ```

6. **`src/test/resources/application.yml`**: change the name too (`name: application-service`). Nothing else: thanks to the H2 test dependency, tests use an in-memory database instead of Postgres.

7. **Nothing to do in `config-repo`**: `config-repo/application-service.yml` already sets port 8083 and `application_db`. Shared settings (Eureka, RabbitMQ, Keycloak, JPA `ddl-auto: update`, `show-sql: true`) come from `config-repo/application.yml`.
8. In IntelliJ: right-click `application-service/pom.xml` → **Add as Maven Project**, then run `ApplicationServiceApplication`.

**Check it works:**
- http://localhost:8761 shows `APPLICATION-SERVICE` as UP (wait ~30 s)
- http://localhost:8083/actuator/health → `{"status":"UP"}`
- After you add an `@Entity`, its table appears in `application_db` (pgAdmin)

## 6. Suggested code structure

```
src/main/java/tn/bureauemploi/applicationservice/
├── ApplicationServiceApplication.java
├── entity/        @Entity classes (tables)               e.g. JobApplication.java
├── repository/    interfaces extends JpaRepository       e.g. JobApplicationRepository.java
├── dto/           what the API receives / returns        e.g. JobApplicationRequest.java, JobApplicationResponse.java
├── service/       business logic (@Service)              e.g. JobApplicationService.java
├── web/           REST controllers (@RestController)     e.g. JobApplicationController.java
├── client/        OpenFeign clients to other services
├── messaging/     RabbitMQ publishers / listeners
└── security/      SecurityConfig + KeycloakRoleConverter (copied, don't change)
```

Minimal example:

```java
@Entity
public class JobApplication {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String ownerId;   // Keycloak user id (jwt.getSubject())
    // ... your fields, getters/setters
}

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {}

@RestController
@RequestMapping("/api/applications")
public class JobApplicationController {
    private final JobApplicationRepository repo;
    public JobApplicationController(JobApplicationRepository repo) { this.repo = repo; }

    @GetMapping
    public List<JobApplication> all() { return repo.findAll(); }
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

## Who you talk to

- **job-service** with OpenFeign (`client/RemoteJobOfferClient`, `GET /api/jobs/summaries`): is the offer open before a candidate applies, and does it belong to the recruiter before every recruiter action. If job-service is down: 503. `ms3.job-service.mode` in `config-repo/application-service.yml` is `remote`; `static` runs MS3 without job-service (the tests use it).
- **reputation-service** with RabbitMQ: an event at every status change (see [EVENTS.md](EVENTS.md)). An accepted application opens a follow-up there.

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

- **Postman**: get a token (folder *1. Keycloak tokens*), then call `http://localhost:8080/api/applications` with *Bearer Token* = `{{token}}`. The collection already has a request for each of your paths (folder *3. Gateway - routes*).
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
