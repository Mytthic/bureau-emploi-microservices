# bureau-emploi-microservices

[![CI](https://github.com/Mytthic/bureau-emploi-microservices/actions/workflows/ci.yml/badge.svg)](https://github.com/Mytthic/bureau-emploi-microservices/actions/workflows/ci.yml)

A job-office ("bureau d'emploi") platform built with a **Spring Boot microservices** architecture.
Student team project (5 members): each member owns one business microservice.

## Architecture

```mermaid
flowchart TB
    web["Website<br/>Angular (4200)"]
    kc["Keycloak (8180)<br/>login and roles"]
    gw["API Gateway (8080)<br/>routes, checks the token, Swagger"]
    subgraph services["Microservices"]
        direction LR
        ms0["MS0 user<br/>Node.js (8089)"]
        ms1["MS1 candidate<br/>(8081)"]
        ms2["MS2 job<br/>(8082)"]
        ms3["MS3 application<br/>(8083)"]
        ms4["MS4 training<br/>(8084)"]
        ms5["MS5 reputation<br/>(8085)"]
    end
    mq["RabbitMQ<br/>events (asynchronous)"]
    db[("PostgreSQL<br/>one database per Java service")]
    mongo[("MongoDB<br/>MS0")]
    eureka["Eureka (8761)<br/>finds the services"]
    config["Config Server (8888)<br/>reads config-repo/"]

    web -->|login| kc
    web -->|"REST + token"| gw
    gw --> services
    services <--> mq
    services --> db
    ms0 --> mongo
    services -.->|register| eureka
    services -.->|settings| config
```

The microservices also call each other directly with **OpenFeign**. All the exchanges, OpenFeign and RabbitMQ,
are listed with a scenario to try in **[docs/architecture.md](docs/architecture.md)**.

## Tech stack

| Concern | Technology |
|---|---|
| Services | Java 17, Spring Boot, Maven; user-service: Node.js, Express |
| Service discovery | Spring Cloud Netflix Eureka |
| Centralized config | Spring Cloud Config Server |
| Routing | Spring Cloud Gateway |
| Security | Keycloak (OAuth2 / OpenID Connect, JWT) |
| Sync communication | OpenFeign |
| Fault tolerance | Resilience4j (circuit breaker of the OpenFeign calls) |
| Async communication | RabbitMQ |
| Database | PostgreSQL (Java services), MongoDB (user-service) |
| API documentation | OpenAPI / Swagger, one page in the gateway |
| Containers | Docker, Docker Compose |
| Orchestration | Kubernetes (job-service) |
| Continuous integration and delivery | GitHub Actions, GitHub Container Registry |
| Monitoring | Prometheus, Grafana |
| Frontend | Angular 22, Angular Material |

## Services and ports

| Service | Folder | Port | Owner |
|---|---|---|---|
| API Gateway | `api-gateway/` | 8080 | Mohamed Aziz Abidi |
| Discovery Server (Eureka) | `discovery-server/` | 8761 | Mohamed Aziz Abidi |
| Config Server | `config-server/` | 8888 | Mohamed Aziz Abidi |
| MS0 – User Service (Node.js) | `user-service/` | 8089 | Mohamed Aziz Abidi |
| MS1 – Candidate Service | `candidate-service/` | 8081 | Eya Mallouli |
| MS2 – Job Service | `job-service/` | 8082 | Iyed Gharssalli |
| MS3 – Application Service | `application-service/` | 8083 | Emna Zaidi |
| MS4 – Training Service | `training-service/` | 8084 | Mohamed Amine Mkaouem |
| MS5 – Reputation Service | `reputation-service/` | 8085 | Mohamed Aziz Abidi |
| Website | `frontend/` | 4200 | the whole team: each member for the screens of their service |

Started by Docker and shared by everyone:

| Tool | Port |
|---|---|
| Keycloak (`docker/keycloak/`) | 8180 |
| RabbitMQ | 5672, web page 15672 |
| PostgreSQL | 5432 |
| MongoDB | 27017 |
| pgAdmin | 5050 |
| Prometheus | 9090 |
| Grafana | 3000 |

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
├── frontend/             Angular website
├── docker/
│   └── keycloak/realm/   Keycloak realm export (imported at startup)
├── k8s/                  job-service in Kubernetes (2 copies)
└── docs/                 architecture.md, Postman collection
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

## API documentation

- **Swagger**: http://localhost:8080/swagger-ui.html shows the API of all the services in one page. Choose the service in the
  list at the top right. To try an endpoint that needs a login: button **Authorize**, then paste a token
  (in Postman, a request of the folder *1. Log in* shows it in `access_token`).
- **Postman**: import [docs/postman/bureau-emploi.postman_collection.json](docs/postman/bureau-emploi.postman_collection.json),
  then right-click the collection → **Run**. It plays a whole story through the gateway, from the sign up to the mediation, and checks each answer.

## Continuous integration (GitHub Actions)

At each push, GitHub builds every service on a clean computer, runs all the tests and checks the Docker Compose file
([.github/workflows/ci.yml](.github/workflows/ci.yml)). The result is in the
[Actions](https://github.com/Mytthic/bureau-emploi-microservices/actions) tab: one line for each service, green or red.

On `main`, when all the checks are green, it also publishes the Docker images in the GitHub Container Registry (delivery, the "CD"),
for example `ghcr.io/mytthic/bureau-emploi-job-service:latest`. A computer can then run a service without its source code.

## Monitoring (Prometheus and Grafana)

Open **http://localhost:3000** (no login needed): one dashboard shows which services are UP or DOWN, the requests, the errors,
the time to answer, the memory and the RabbitMQ events.

1. Each service publishes its numbers on `/actuator/prometheus` (Micrometer in Spring, `prom-client` in Node.js).
2. **Prometheus** reads them every 5 seconds and keeps them: [docker/monitoring/prometheus.yml](docker/monitoring/prometheus.yml).
   http://localhost:9090/targets shows who answers.
3. **Grafana** draws them. The dashboard is a file of the project, loaded at the start: `docker/monitoring/grafana/`.

To see it work: `docker compose stop job-service`, its box becomes red in a few seconds. Then `docker compose start job-service`,
and wait one minute until it has started again.

Prometheus sees only the services that run in Docker, not those started in IntelliJ.

## Load balancing and fault tolerance

A second copy of job-service can run next to the first one ([docker/docker-compose.scale.yml](docker/docker-compose.scale.yml)).
With the project already running, in `docker/`:

```bash
docker compose -f docker-compose.yml -f docker-compose.scale.yml up -d job-service-2
```

1. http://localhost:8761 shows two instances of `JOB-SERVICE`, and Grafana shows `job-service-2`.
2. **Load balancing**: refresh the job offers many times. The gateway (`lb://job-service`) sends one request to each copy in turn:
   in Grafana, the two lines are the same.
3. **Fault tolerance**: `docker stop job-service`. The offers still open, the other copy answers.
4. To finish: `docker start job-service`, then `docker rm -f job-service-2`.

If an instance stops suddenly, the gateway sends a reading (`GET`) again to the other one (filter `Retry` in `config-repo/api-gateway.yml`).
A writing is not sent again, because it could be done twice: the user sees an error and tries again.

When a service does not answer, a **circuit breaker** (Resilience4j) stops the OpenFeign calls to it for 20 seconds, so the others do not
wait for it. Grafana shows the state of each circuit. How it works and how to show it: [docs/architecture.md](docs/architecture.md#circuit-breaker-resilience4j).

### With Kubernetes

job-service can also run in Kubernetes with 2 copies, while the rest of the project stays in Docker Compose.
Kubernetes shares the requests between the copies and replaces a copy that stops. The files, the commands and the demo
are in **[k8s/README.md](k8s/README.md)**.

## Guides for each service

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
