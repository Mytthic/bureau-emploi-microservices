# MS3 – Events on RabbitMQ

MS3 (application-service) publishes **one event each time an application changes status**.
MS5 (reputation-service) can listen to `application.accepted` to start a follow-up
(after checking that the hiring really happened, MS3 document, step 8).

## Where

| | |
|---|---|
| Exchange | `bureau.exchange` (type **topic**, durable) |
| Routing key | `application.<status>` (see table) |
| Content type | `application/json` (UTF-8) |
| Message id | `eventId` (same value as in the JSON): use it to ignore a duplicate |

| Status | Event type (`eventType`, also in the AMQP `type` header) | Routing key |
|---|---|---|
| SUBMITTED | `ApplicationSubmitted` | `application.submitted` |
| UNDER_REVIEW | `ApplicationUnderReview` | `application.under-review` |
| SHORTLISTED | `ApplicationShortlisted` | `application.shortlisted` |
| INTERVIEWING | `ApplicationInterviewing` | `application.interviewing` |
| ACCEPTED | `ApplicationAccepted` | `application.accepted` |
| REJECTED | `ApplicationRejected` | `application.rejected` |
| WITHDRAWN | `ApplicationWithdrawn` | `application.withdrawn` |
| (warning of the admin) | `ApplicationWarned` | `application.warned` (the status does not change) |
| (deleted by the candidate) | `ApplicationDeleted` | `application.deleted` (`oldStatus` = last status, `newStatus` = null) |

## JSON

```json
{
  "eventId": "7c4e...",
  "eventType": "ApplicationAccepted",
  "occurredAt": "2026-12-04T12:30:00.123",
  "applicationId": "0b1f...",
  "candidateId": "2071b730-bc1c-4432-bd32-b01b462859d5",
  "jobOfferId": "1111...",
  "oldStatus": "INTERVIEWING",
  "newStatus": "ACCEPTED",
  "changedBy": "<Keycloak id of the recruiter>",
  "comment": "Evaluation positive",
  "candidateName": "Ahmed Candidat",
  "jobTitle": "Java Developer",
  "companyName": "TechCorp",
  "recruiterId": "<Keycloak id of the recruiter who owns the offer>"
}
```

`candidateId` = Keycloak user id (`sub`) of the candidate. `oldStatus` is `null` for `ApplicationSubmitted`.
`jobTitle`, `companyName` and `recruiterId` are `null` if job-service did not answer. user-service (MS0) uses them to
write the notifications (queue `user.notifications.queue`).

## Interviews

| Event type | Routing key | When |
|---|---|---|
| `InterviewScheduled` | `interview.scheduled` | the recruiter plans an interview |
| `InterviewConfirmed` | `interview.confirmed` | the candidate accepts the date |
| `InterviewRescheduleRequested` | `interview.reschedule-requested` | the candidate asks for another date |
| `InterviewRescheduled` | `interview.rescheduled` | the recruiter chooses another date |
| `InterviewCancelled` | `interview.cancelled` | one of them cancels (`cancelledBy` = `CANDIDATE` or `RECRUITER`) |

```json
{ "eventId": "uuid", "eventType": "InterviewScheduled", "occurredAt": "2026-12-30T10:00:00", "interviewId": "uuid",
  "applicationId": "uuid", "candidateId": "uuid", "recruiterId": "uuid", "candidateName": "Ahmed Candidat",
  "jobTitle": "Java Developer", "companyName": "TechCorp", "scheduledAt": "2027-01-05T10:00:00", "cancelledBy": null }
```

user-service (MS0) uses them for the notifications.

## Events we receive (from MS0 user-service)

| Routing key | Queue | What we do |
|---|---|---|
| `user.updated` | `application.user-updated.queue` | copy the new name on the applications of this candidate |
| `user.deleted` | `application.user-deleted.queue` | erase the applications of this candidate, with the CVs and interviews |

Class: `UserListener`. All the services receive these events: a user without an application is ignored.

## How to listen (in MS5)

```java
// Your own queue, bound to the routing keys you need
@Bean Queue acceptedQueue() { return QueueBuilder.durable("ms5.application-accepted").build(); }
@Bean Binding acceptedBinding(Queue acceptedQueue) {
    return BindingBuilder.bind(acceptedQueue).to(new TopicExchange("bureau.exchange")).with("application.accepted");
}

@RabbitListener(queues = "ms5.application-accepted")
public void onAccepted(String json) { ... }   // or a record + Jackson2JsonMessageConverter
```

## Reliability: transactional outbox

The event is written in the table `outbox_events` **in the same transaction** as the status change,
then `OutboxPublisher` sends the pending rows every 5 s. If RabbitMQ is down, the rows stay
pending (`published_at` is NULL) and are sent when it is back: no event is lost.
Delivery is **at least once**: a consumer may receive the same `eventId` twice.

For development, MS3 also creates the queue `ms3.application-events.monitor` (bound to `application.#`,
max 1000 messages) so you can see the events in the RabbitMQ UI (http://localhost:15672, Queues tab).
