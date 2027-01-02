# training-service - RabbitMQ events

Exchange `bureau.exchange` (topic, durable, shared by the team). JSON messages, `messageId` = `eventId`.

| Event | Routing key | When |
|---|---|---|
| `TrainerDeactivated`, `TrainerActivated` | `trainer.deactivated`, `trainer.activated` | the admin closes or opens the profile of a trainer (only `trainerId`) |
| `TrainingSubmitted` | `training.submitted` | a trainer sends a training to the admin (only the training and its trainer) |
| `TrainingApproved`, `TrainingRejected` | `training.approved`, `training.rejected` | the decision of the admin |
| `TrainingArchived` | `training.archived` | an admin archives the training of a trainer |
| `TrainingSessionAssigned` | `training.session-assigned` | a session is given to another trainer |
| `TrainingSessionChanged` | `training.session-changed` | new dates, place or link: one event for each candidate |
| `TrainingSessionStarted`, `TrainingSessionCancelled` | `training.session-started`, `training.session-cancelled` | one event for each candidate |
| `TrainingEnrollmentCancelled` | `training.enrollment-cancelled` | a candidate frees the seat |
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
  "candidateName": "Ahmed Candidat",
  "trainerId": "uuid (Keycloak id of the trainer)",
  "sessionId": "uuid",
  "trainingId": "uuid",
  "trainingTitle": "Spring Boot",
  "category": "IT",
  "finalResult": "PASSED",
  "certificateId": "uuid",
  "certificateNumber": "BE-2027-K7QM4XPA",
  "verificationCode": "ABCD-EFGH-JKLM-NPQR",
  "issueDate": "2027-02-08"
}
```

`finalResult` is only in `TrainingCompleted` and `CertificateIssued`; an event for the trainer has no candidate. The four certificate fields are only in
`CertificateIssued`. MS1 listens to it (`candidate.certificate-issued.queue`): the certificate appears in the dossier.

## Events received from user-service (MS0)

| Routing key | Queue | What we do |
|---|---|---|
| `user.updated` | `training.user-updated.queue` | copy the new name; hide the trainings of a blocked trainer |
| `user.deleted` | `training.user-deleted.queue` | free the seats; cancel the sessions and archive the trainings of a trainer |

**To listen:** bind your own queue to `bureau.exchange` with the routing key you need. Delivery is "at least once":
ignore an `eventId` you already handled.

**To see them:** http://localhost:15672 (`admin` / `rabbit_dev`), queue `ms4.training-events.monitor`, *Get messages*.
