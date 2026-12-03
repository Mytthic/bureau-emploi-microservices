# MS0 – test-service (the template)

A tiny service that proves the whole chain works: **Keycloak → API Gateway → Eureka → service**. It is also the **template**: every teammate copies it to start MS1–MS5. See the `README.md` inside your own service folder for the step-by-step guide.

| | |
|---|---|
| Name / Eureka | `test-service` |
| Port | 8089 (`config-repo/test-service.yml`) |
| Database | none (DataSource auto-config is excluded in `config-repo/test-service.yml`) |
| Gateway path | `/api/test/**` |
| Endpoint | `GET /api/test/hello` → username and roles from the token |

## What's inside (and what you keep when you copy it)

| File | Role | Keep? |
|---|---|---|
| `pom.xml` | Spring Boot 3.5.16, Spring Cloud 2025.0.3, Web, Eureka Client, Config Client, OAuth2 Resource Server, Actuator | Yes (change artifactId, add JPA + PostgreSQL) |
| `src/main/resources/application.yml` | only `spring.application.name` + `spring.config.import` | Yes (change the name) |
| `src/test/resources/application.yml` | lets tests run without Config Server / Eureka / Keycloak | Yes (change the name; add the H2 test dependency when you add JPA) |
| `security/SecurityConfig.java` | validates the JWT, `/actuator/health` public, rest authenticated, `@EnableMethodSecurity` | Yes, unchanged |
| `security/KeycloakRoleConverter.java` | `realm_access.roles` → `ROLE_xxx` | Yes, unchanged |
| `web/HelloController.java` | the demo endpoint | No |

## Run it

Start Docker, `discovery-server`, `config-server`, `api-gateway`, then `TestServiceApplication`.

In Postman (`docs/postman/bureau-emploi.postman_collection.json`): **Token ahmed**, then **Whole chain test → GET /api/test/hello**:

```json
{ "message": "Hello ahmed, the whole chain works!", "username": "ahmed",
  "roles": ["ROLE_CANDIDAT"], "servedBy": "test-service on port 8089" }
```

Without a token: **401**. Right after starting: a **503** means the gateway doesn't see it in Eureka yet, wait 30 s.
