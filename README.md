# bureau-emploi-microservices

A job-office ("bureau d'emploi") platform built with a **Spring Boot microservices** architecture.
Student team project (5 members): each member owns one business microservice.

## Architecture

```
                    ┌──────────────────────┐
   Frontend  ─────► │  API Gateway (8080)  │ ◄──── Keycloak (8180)  (OAuth2 / JWT)
 (Angular/React)    └──────────┬───────────┘
                               │ routes requests
       ┌───────────┬───────────┼────────────┬──────────────┐
       ▼           ▼           ▼            ▼              ▼
  candidate     job        application   training      reputation
  (MS1 8081)  (MS2 8082)   (MS3 8083)   (MS4 8084)    (MS5 8085)
       │           │           │            │              │
       └──── OpenFeign (sync) / RabbitMQ (async events) ───┘
                               │
                         PostgreSQL (one DB per service)

  Discovery Server — Eureka (8761): every service registers here
  Config Server (8888): serves configuration from config-repo/
```

## Tech stack

| Concern | Technology |
|---|---|
| Services | Java 17, Spring Boot, Maven; user-service: Node.js, Express |
| Service discovery | Spring Cloud Netflix Eureka |
| Centralized config | Spring Cloud Config Server |
| Routing | Spring Cloud Gateway |
| Security | Keycloak (OAuth2 / OpenID Connect, JWT) |
| Sync communication | OpenFeign |
| Async communication | RabbitMQ |
| Database | PostgreSQL (Java services), MongoDB (user-service) |
| Containers | Docker, Docker Compose |
| Frontend | Angular or React |

## Services and ports

| Service | Folder | Port | Owner |
|---|---|---|---|
| API Gateway | `api-gateway/` | 8080 | _TBD_ |
| Discovery Server (Eureka) | `discovery-server/` | 8761 | _TBD_ |
| Config Server | `config-server/` | 8888 | _TBD_ |
| MS0 – User Service (Node.js) | `user-service/` | 8089 | _TBD_ |
| MS1 – Candidate Service | `candidate-service/` | 8081 | _TBD_ |
| MS2 – Job Service | `job-service/` | 8082 | _TBD_ |
| MS3 – Application Service | `application-service/` | 8083 | _TBD_ |
| MS4 – Training Service | `training-service/` | 8084 | _TBD_ |
| MS5 – Reputation Service | `reputation-service/` | 8085 | _TBD_ |
| Keycloak | `docker/keycloak/` | 8180 | _TBD_ |
| RabbitMQ | (docker) | 5672 / 15672 (UI) | _TBD_ |
| PostgreSQL | (docker) | 5432 | _TBD_ |
| MongoDB | (docker) | 27017 | _TBD_ |
| pgAdmin | (docker) | 5050 | _TBD_ |
| Frontend | `frontend/` | 4200 (Angular) / 5173 (React) | _TBD_ |

## Repository layout

```
.
├── api-gateway/          Spring Cloud Gateway
├── discovery-server/     Eureka server
├── config-server/        Spring Cloud Config server
├── config-repo/          Config files (*.yml) served by the config server
├── user-service/         MS0 (Node.js + MongoDB)
├── candidate-service/    MS1
├── job-service/          MS2
├── application-service/  MS3
├── training-service/     MS4
├── reputation-service/   MS5
├── frontend/             Angular or React app
├── docker/
│   └── keycloak/realm/   Keycloak realm export (imported at startup)
└── docs/                 Diagrams, reports, API docs
```

## Prerequisites

- JDK 17, Maven 3.9+
- Docker Desktop (with docker compose)
- Node.js + npm (frontend)
- Git, IntelliJ IDEA (or VS Code), Postman

## Getting started

### Start the whole project with Docker

Only Docker Desktop is needed (no Java, no Node.js):

```bash
cd docker
cp .env.example .env           # first time only (Windows: copy .env.example .env); keep the dev passwords
docker compose up -d --build   # the first build downloads the libraries: it can take a long time
docker compose ps              # all the services should be "healthy"
```

Then open http://localhost:4200. Give the services about one minute to register in Eureka (http://localhost:8761).

How it works ([docker/docker-compose.yml](docker/docker-compose.yml)):

- Each service has a `Dockerfile` with two steps: build with Maven (or npm), then a small image with only what is needed to run.
- The containers start in order, thanks to the health checks: databases, RabbitMQ, Keycloak and Eureka, then the Config Server,
  then the microservices and the gateway, then the website.
- In Docker, `localhost` is the container itself. The addresses are environment variables (`POSTGRES_HOST`, `RABBITMQ_HOST`,
  `KEYCLOAK_URL`...) read by `config-repo`; without them, the services use `localhost`.
- The data stays in Docker volumes, and the CV files in `uploads/`. `docker compose down` keeps them, `docker compose down -v` deletes the volumes.

After a change in one service: `docker compose up -d --build job-service`.

### Work on the code (IntelliJ)

Start only the infrastructure, then run the services in IntelliJ (`discovery-server`, `config-server`, the services, `api-gateway`)
and the website with `npm start` in `frontend/`. The ports are the same, so stop a container before you run its service in IntelliJ.

```bash
docker compose stop            # if the whole project is running
docker compose up -d keycloak rabbitmq mongodb pgadmin
```

### Keycloak (realm `bureau-emploi`)

The realm is imported automatically at startup from `docker/keycloak/realm/bureau-emploi-realm.json`
(only if it doesn't exist yet — to re-import after editing the file, delete the realm in the admin console or run `docker compose down -v`).

- Roles: `CANDIDAT` (default for new users), `RECRUTEUR`, `FORMATEUR`, `AGENT_MEDIATION`, `ADMIN` (the last two are given by the admin only)
- The design of the login pages is in `docker/keycloak/themes/bureau-emploi`
- The accounts are created on the website (`user-service`), not on the Keycloak page. If your realm was imported before
  user-service existed, run once: `cd user-service`, `npm install`, `npm run setup-keycloak`
- Clients: `user-service` (confidential, manages the users), `frontend` (public, authorization code + PKCE), `api-gateway` (confidential, dev secret `api-gateway-dev-secret`)
- Dev test users (password = username + `123`): `ahmed` CANDIDAT, `sarah` RECRUTEUR, `mohamed` FORMATEUR, `nadia` AGENT_MEDIATION, `admin` ADMIN
- Issuer URI: `http://localhost:8180/realms/bureau-emploi`

## Guides for each service

Every service folder has its own `README.md` with everything needed to start: setup, ports, logins, how to create the service from the MS0 template, security, OpenFeign/RabbitMQ examples and troubleshooting.

| Service | Guide |
|---|---|
| MS0 user-service | [user-service/README.md](user-service/README.md) |
| MS1 candidate-service | [candidate-service/README.md](candidate-service/README.md) |
| MS2 job-service | [job-service/README.md](job-service/README.md) |
| MS3 application-service | [application-service/README.md](application-service/README.md) |
| MS4 training-service | [training-service/README.md](training-service/README.md) |
| MS5 reputation-service | [reputation-service/README.md](reputation-service/README.md) |
| Eureka / Config / Gateway | [discovery-server](discovery-server/README.md) · [config-server](config-server/README.md) · [api-gateway](api-gateway/README.md) |

## Team workflow

- One branch per feature: `feature/<service>-<short-description>`
- Open a pull request into `main`; at least one teammate reviews before merging.
- Never commit secrets (`.env` files are ignored).
