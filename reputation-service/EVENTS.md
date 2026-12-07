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
  "applicationId": "3f2b...uuid",
  "candidateId":   "9a1c...uuid",
  "recruiterId":   "77de...uuid",
  "jobOfferId":    "c0ff...uuid",
  "acceptedAt":    "2026-12-07T18:00:00"
}
```

- `applicationId`, `candidateId`, `recruiterId` are **required**. Without them the message goes to the dead-letter queue.
- Idempotent: the same `applicationId` twice creates only one follow-up.
- MS5 queue: `reputation.application-accepted.queue` (binding `application.accepted`),
  dead-letter queue: `reputation.application-accepted.dlq`.

**MS3 side (example):**

```java
rabbitTemplate.convertAndSend("bureau.exchange", "application.accepted", event);
```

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

## Test by hand (RabbitMQ UI)

http://localhost:15672 (`admin` / `rabbit_dev`) → **Exchanges** → `bureau.exchange` → **Publish message**:
- Routing key: `application.accepted`
- Properties: `content_type` = `application/json`
- Payload: the JSON above (with real UUIDs)

Then `GET /api/follow-ups?status=PENDING_CONFIRMATION` as nadia shows the new follow-up.
The Postman folder **"Step 8 - RabbitMQ"** does all of this automatically.
