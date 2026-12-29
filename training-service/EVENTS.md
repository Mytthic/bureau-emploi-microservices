# training-service - RabbitMQ events

Exchange `bureau.exchange` (topic, durable, shared by the team). JSON messages, `messageId` = `eventId`.

| Event | Routing key | When |
|---|---|---|
| `TrainingEnrollmentCreated` | `training.enrollment-created` | a candidate enrolls |
| `TrainingCompleted` | `training.completed` | the trainer records the final result (`PASSED` or `FAILED`) |
| `CertificateIssued` | `certificate.issued` | a certificate is generated |

```json
{
  "eventId": "uuid",
  "eventType": "CertificateIssued",
  "occurredAt": "2027-02-08T10:15:00",
  "enrollmentId": "uuid",
  "candidateId": "uuid (Keycloak id of the candidate)",
  "sessionId": "uuid",
  "trainingId": "uuid",
  "trainingTitle": "Spring Boot",
  "category": "IT",
  "finalResult": "PASSED",
  "certificateId": "uuid",
  "certificateNumber": "BE-2027-K7QM4XPA"
}
```

`finalResult` is absent from `TrainingEnrollmentCreated`. `certificateId` and `certificateNumber` are only in `CertificateIssued`.

**To listen:** bind your own queue to `bureau.exchange` with the routing key you need. Delivery is "at least once":
ignore an `eventId` you already handled.

**To see them:** http://localhost:15672 (`admin` / `rabbit_dev`), queue `ms4.training-events.monitor`, *Get messages*.
