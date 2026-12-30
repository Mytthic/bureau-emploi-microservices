# MS4 - what was built, and how to present it

Port 8084, database `training_db`. The team's setup guide is still in [README.md](README.md).

## Run and test

```bat
mvnw.cmd test                 (automatic tests, no Docker needed)
mvnw.cmd spring-boot:run      (Docker, Eureka, Config Server and the gateway must be running)
```

- Swagger: http://localhost:8084/swagger-ui.html
- Postman: import `postman/training-service.postman_collection.json`, then **Run** the collection in order.

## Where is what

| Package | Role |
|---|---|
| `controller` | receives the HTTP request, checks the role (`@PreAuthorize`) |
| `service` | the business rules |
| `repository` | the SQL queries (Spring Data JPA) |
| `entity`, `enums` | the 5 tables and their statuses |
| `dto`, `mapper` | what the API receives and returns: never the entities themselves |
| `security` | Keycloak token -> Spring roles, public catalogue |
| `client` | the calls to MS1 and MS2 (OpenFeign) |
| `messaging` | the outbox and RabbitMQ |
| `exception` | every error becomes the same JSON |
| `resources/db/migration` | the SQL that creates the tables (Flyway) |

## Statuses

- **Training**: `DRAFT` -> `SUBMITTED` (its trainer) -> `APPROVED` (admin) -> `PUBLISHED` (its trainer) -> `ARCHIVED`.
  The admin can refuse a `SUBMITTED` training with a reason: it goes back to `DRAFT`
- **Session**: `SCHEDULED` -> `IN_PROGRESS` -> `COMPLETED`, or `SCHEDULED` -> `CANCELLED`
- **Enrollment**: `REGISTERED` -> `IN_PROGRESS` -> `COMPLETED`, or `REGISTERED` -> `CANCELLED`

## Questions the teacher may ask

**How do you avoid overbooking?** `TrainingSessionRepository.lockById` does a `SELECT ... FOR UPDATE`: the session row is
locked while we count the seats, so two candidates are handled one after the other. `LastSeatTest` sends 10 candidates
at the same time for 3 seats: exactly 3 succeed.

**What if RabbitMQ is down?** The event is saved in `outbox_events` in the same transaction as the enrollment.
`OutboxPublisher` sends the waiting rows every 5 seconds, so nothing is lost (transactional outbox).

**Why check the token again if the gateway did it?** Someone could call port 8084 directly.

**Why is there no foreign key on `candidate_id`?** The candidate lives in another service with its own database.

**What happens when a candidate cancels, then comes back?** The same row is used again, because
`UNIQUE(candidate_id, session_id)` allows only one.

**Why Flyway?** The tables are created by versioned SQL files, with the constraints of the document
(`capacity > 0`, `end_date >= start_date`, progress between 0 and 100). Never edit a file that has already run: add `V4__...sql`.

## Choices that are not in the document (to confirm with the team)

1. `candidateId` = the Keycloak user id, like MS3 and MS5.
2. To enroll, a candidate needs a dossier in MS1 (`training.candidate-check.mode: remote`). No dossier: 409. MS1 stopped: 503.
   To work on this service alone, start it with `CANDIDATE_CHECK_MODE=static`: every CANDIDAT is accepted.
3. Extra endpoints needed by the scenario: start / complete / cancel a session, cancel an enrollment, "mine" lists,
   edit and archive a training, verify a certificate.
4. A session cannot start before its start date.
5. Editing an `APPROVED` or `PUBLISHED` training sends it back to `SUBMITTED`. Once approved, a training that was
   already published goes back to the catalogue alone. The enrolled candidates keep their seats.
6. `Enrollment` also stores `candidateName` (from the token) for the trainer's list and the certificate.
7. Verifying a certificate is public (gateway and service): an employer has no account. The QR code of the PDF opens
   the page with the code already typed. Its address is `training.website-url` (`WEBSITE_URL`).
8. `PASSED` needs a progress of 100% and is possible from the last day of the session. `FAILED` is possible at any time.
9. The meeting link is private: enrolled candidates, the trainer and the admin. An online session needs it to start.
10. No overlap: a trainer cannot run, and a candidate cannot follow, two sessions on the same day. A session starts
    within one year and lasts one year at most.
11. "Trainings for you" (`GET /api/trainings/recommended`): MS4 asks MS2 (`GET /api/jobs/matches`), which asks MS1.
12. When an account is deleted (`user.deleted`): the seats of the candidate are free again; the sessions of the trainer
    are cancelled and the trainings archived. The certificates stay valid.
