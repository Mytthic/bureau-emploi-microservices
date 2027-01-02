# reputation-service – RabbitMQ events

All services share one **topic exchange**: `bureau.exchange` (durable).
Messages are **JSON** (`content_type: application/json`), dates in ISO format (`2026-12-07T18:00:00`).
Unknown extra fields are ignored by the consumer, so a producer can add fields without breaking anybody.

> To agree with the team: once everyone is OK, this file can move to `docs/events.md`.

## Consumed by MS5

### `application.accepted` — sent by MS3 (application-service)

When a recruiter accepts an application. MS5 opens an `EmploymentFollowUp` (status `PENDING_CONFIRMATION`).

```json
{
  "eventId":       "7c4e...uuid",
  "eventType":     "ApplicationAccepted",
  "occurredAt":    "2026-12-04T12:30:00.123",
  "applicationId": "3f2b...uuid",
  "candidateId":   "9a1c...uuid (Keycloak id of the candidate)",
  "jobOfferId":    "c0ff...uuid",
  "oldStatus":     "INTERVIEWING",
  "newStatus":     "ACCEPTED",
  "changedBy":     "77de...uuid (Keycloak id of the recruiter who accepted)",
  "comment":       "Evaluation positive"
}
```

This is the message described in `application-service/EVENTS.md`.

- `applicationId`, `candidateId` and `changedBy` are **required**. Without them the message goes to the dead-letter queue.
- **The company is `changedBy`**: only the recruiter who owns the offer can accept, and one recruiter = one company.
  If MS3 sends a `recruiterId` one day, MS5 uses it instead.
- Idempotent: the same `applicationId` twice creates only one follow-up.
- MS5 queue: `reputation.application-accepted.queue` (binding `application.accepted`),
  dead-letter queue: `reputation.application-accepted.dlq`.

**MS3 side (example):**

```java
rabbitTemplate.convertAndSend("bureau.exchange", "application.accepted", event);
```

### `user.updated` — sent by MS0 (user-service)

When a user changes their account, or when the admin blocks it or changes its role. If the user is a mediation agent,
MS5 copies the new `firstName` and `lastName`, and remembers if the account can still be used (`UserListener`).
The other users are ignored. Queue: `reputation.user-updated.queue`.
The JSON is described in `user-service/README.md`.

### `user.deleted` — sent by MS0 (user-service)

If the user was a mediation agent, the agent can't receive cases any more, and the admin can give the open cases to
another agent. The history keeps the name. Queue: `reputation.user-deleted.queue`.

## Published by MS5

### `complaint.opened` — when Nadia opens an official complaint

```json
{
  "eventId":             "uuid (unique per message)",
  "eventType":           "ComplaintOpened",
  "version":             1,
  "complaintId":         "uuid",
  "complaintRequestId":  "uuid",
  "requesterKeycloakId": "uuid (the candidate)",
  "targetRecruiterId":   "uuid (the company, MS2 recruiter)",
  "type":                "WORKING_HOURS | SALARY | WORKING_CONDITIONS | CONTRACT | HARASSMENT | DISCRIMINATION | OTHER",
  "agentId":             "uuid",
  "openedAt":            "2026-12-07T18:05:00"
}
```

- Confidential: no subject, no description, only ids and the type.
- Sent **after the database commit**. If RabbitMQ is down at that moment the event is only logged
  (a transactional outbox would retry it: possible improvement).
- To receive it, bind your own queue to `bureau.exchange` with routing key `complaint.opened`.

### `complaint-request.submitted` — when a candidate asks for help

```json
{ "eventId": "uuid", "eventType": "ComplaintRequestSubmitted", "version": 1,
  "requestId": "uuid", "submittedAt": "2026-12-30T10:00:00" }
```

Confidential: it does not say who asked, nor why. user-service (MS0) receives it and notifies the agents.

### Decisions, for the notifications of user-service (MS0)

| Routing key | When | Ids in the message |
|---|---|---|
| `complaint-request.taken`, `.rejected` | an agent reads, or refuses, a request for help | `candidateId` |
| `complaint.resolved`, `.escalated` | the mediation is finished | `candidateId` |
| `follow-up.confirmed` | the hire is confirmed | `candidateId` |
| `review.submitted`, `.disputed` | a review must be checked | none |
| `review.published`, `.rejected`, `.replied` | the decision of the agent, the answer of the company | `candidateId` (author), `recruiterId` |
| `review.kept`, `.removed` | the decision about a contested review | the same |
| `recommendation.submitted`, `.disputed` | a recommendation must be checked | none |
| `recommendation.approved`, `.rejected`, `.kept`, `.removed` | the decision of the agent | `candidateId`, `authorId` |
| `agent.deactivated`, `.activated` | the admin closes or opens the profile of an agent | `agentId` |
| `agent.cases-received` | the admin gives the cases of an agent to another one | `agentId` |

```json
{ "eventId": "uuid", "eventType": "ReviewPublished", "version": 1, "subjectId": "uuid (the review)",
  "candidateId": "uuid", "recruiterId": "uuid", "occurredAt": "2026-12-30T10:00:00" }
```

Confidential: only ids, never a name or a text. One class for all of them: `ReputationEvent`.

## Test by hand (RabbitMQ UI)

http://localhost:15672 (`admin` / `rabbit_dev`) → **Exchanges** → `bureau.exchange` → **Publish message**:
- Routing key: `application.accepted`
- Properties: `content_type` = `application/json`
- Payload: the JSON above (with real UUIDs)

Then `GET /api/follow-ups?status=PENDING_CONFIRMATION` as nadia shows the new follow-up.
The Postman folder **"Step 8 - RabbitMQ"** does all of this automatically.
