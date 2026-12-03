# api-gateway – port 8080

The single entry point: the frontend and Postman only call http://localhost:8080. The gateway checks the Keycloak token, then forwards the request (with the `Authorization` header) to the right service found in Eureka.

- Start it **third** (after Eureka and Config Server).
- Routes and CORS: `config-repo/api-gateway.yml` (Spring Cloud Gateway WebFlux). After a change, **restart the gateway**.
- Security rules: `src/main/java/tn/bureauemploi/apigateway/security/SecurityConfig.java`
  - public: `OPTIONS`, `/actuator/health`, `GET /api/jobs/**`, `GET /api/trainings/**`, `GET /api/skills/**`
  - `/api/admin/**`: role `ADMIN`
  - everything else: valid token
- `KeycloakRoleConverter`: `realm_access.roles` → `ROLE_xxx`.
- CORS allows http://localhost:4200, :3000 and :5173.

| Path prefix | Service |
|---|---|
| `/api/candidates`, `/api/skills` | MS1 candidate-service (8081) |
| `/api/recruiters`, `/api/jobs` | MS2 job-service (8082) |
| `/api/applications`, `/api/interviews` | MS3 application-service (8083) |
| `/api/trainers`, `/api/trainings`, `/api/sessions`, `/api/enrollments`, `/api/certificates` | MS4 training-service (8084) |
| `/api/reviews`, `/api/recommendations`, `/api/follow-ups`, `/api/complaint-requests`, `/api/complaints`, `/api/mediation`, `/api/agents` | MS5 reputation-service (8085) |
| `/api/test` | MS0 test-service (8089) |

Port 8080 busy? A Windows Tomcat service may hold it: `services.msc` → stop **Apache Tomcat**, startup type *Manual*.

Answers you will see: **401** no/invalid token, **403** wrong role, **503** the target service isn't UP in Eureka yet.
