# MS5 – Reputation & Mediation Service: design decisions

Port 8085 · database `reputation_db` · package `tn.bureauemploi.reputationservice` · all ids are `UUID`.
Owner: Mohamed Aziz Abidi. Decisions taken together on 4 and 7 December 2026. Updated at the end of step 9 with what was really built.

## 1. Decisions

| # | Topic | Decision |
|---|---|---|
| 1 | Owner | Mohamed Aziz Abidi builds and presents MS5: step by step, commented code, tested in IntelliJ + Postman. |
| 2 | Other services (MS1, MS2, MS3) | MS5 works **alone** first. `recruiterId` is now checked: MS5 asks MS2 with OpenFeign (`client/CompanyDirectory`), 503 if MS2 is stopped. The `candidateId` of a recommendation is checked the same way with MS1 (`client/CandidateDirectory`). `applicationId` comes from the RabbitMQ event of MS3. All the services store the same id for a person, the Keycloak id, so candidateId = Keycloak id (`LocalIdentityLookup`). |
| 3 | Who writes a review | Any **CANDIDAT** (the "employee"). Review starts `PENDING`. Nadia publishes it only if she has checked the author (`authorVerified = true`), otherwise 409. Rejecting needs a note. Only `PUBLISHED` and `DISPUTED` reviews are public, without the author's id. |
| 4 | Statuses | See section 3. Every status class has a `canMoveTo(next)` method, so a forbidden move gives 409. |
| 5 | Extra fields | Added (see section 2). |
| 6 | Who reads recommendations | The candidate (all of their own, limited view), AGENT_MEDIATION, ADMIN and **any RECRUTEUR** (APPROVED only). A **disputed** recommendation is hidden from recruiters until Nadia decides. Later: only a recruiter who received an application from the candidate (call to MS3). |
| 7 | Disputes | The **RECRUTEUR** disputes or replies to reviews about **their** company (recruiter = company). The **CANDIDAT** disputes recommendations about themself (anyone else gets 403). **Only Nadia decides**, no veto. `recruiterId` = the Keycloak id of the recruiter, so a recruiter of another company gets 403. |
| 8 | Paths | Gateway prefixes used as they are: `/api/reviews`, `/api/recommendations`, `/api/follow-ups`, `/api/complaint-requests`, `/api/complaints`, `/api/mediation` (Nadia's dashboard), `/api/agents`. |
| 9a | RabbitMQ | Listen to `application.accepted` (creates a follow-up, idempotent, bad message → dead-letter queue). Publish `complaint.opened` **after the database commit** (`@TransactionalEventListener(AFTER_COMMIT)`). The outbox pattern was not built: it is the next improvement (see section 6). Contract in `EVENTS.md`. |
| 9b | Tables | `ddl-auto: update` (Hibernate creates the tables), same as the team. No Flyway. |
| 10 | API contract | springdoc generates the OpenAPI contract: http://localhost:8085/v3/api-docs and Swagger UI http://localhost:8085/swagger-ui.html (public, direct on 8085 only). |

**Extra business rules added while building**

- One review per candidate per company (unique constraint, 409 the second time).
- One follow-up per application (unique `applicationId`, 409 or ignored for a repeated event).
- No self-recommendation (409).
- A complaint request linked to a follow-up must use the candidate's **own** follow-up (403) and it must be **ACTIVE** (409).
- An agent must have an **active** agent profile to work (404 with a hint if there is none, 409 if it is deactivated).
- Only the agent in charge of a case (or ADMIN for reading) can work on it: Nadia sees her own complaints, the admin sees all.
- A complaint can't be resolved before at least one mediation action (409 with a hint).
- One recommendation per author and candidate, and one request for help at a time for the same follow-up or problem (409).
- The candidate reads the name and the company of the author of a recommendation. The author of a review stays hidden for the public: only the agent and the admin see the name.
- When an agent checks a review, MS5 says if the company hired the author (`workLink`, read in the follow-ups). Without a confirmed hire, a note is required to publish (400).
- A refused review can be corrected by its author: it goes back to PENDING.
- A review or a recommendation can be disputed **once**. If the agent keeps it, a second dispute gives 409.
- "Did not start": the agent closes a follow-up whose hire never happened. `hireConfirmedAt` stays empty.
- The notes of the agent on a follow-up are private: `/api/follow-ups/me` does not return them.
- When the account of an agent is blocked or deleted, the agent can't receive cases any more, and the admin gives the open cases to another active agent (a line is added in the mediation log).

## 2. Tables

`FK` = real foreign key inside `reputation_db`. `ext` = UUID of another service, no SQL foreign key.

**mediation_agent**: id, keycloakUserId (unique), firstName, lastName, specialty, active, accountActive (copied from MS0)

**company_review**: id, recruiterId (ext MS2 = the company), authorKeycloakId, authorName (agents and admin only), rating (1–5), comment, authorVerified, status, moderationNote, disputeReason, recruiterResponse, respondedAt, agentId (FK, 0..1), createdAt. Unique (recruiterId, authorKeycloakId).

**candidate_recommendation**: id, candidateId (ext MS1), authorKeycloakId, authorName, authorCompany, professionalRelationship, content, status, moderationNote, disputeReason, agentId (FK, 0..1), createdAt

**employment_follow_up**: id, applicationId (ext MS3, unique), candidateId (ext MS1), recruiterId (ext MS2), status, hireConfirmedAt, notes, agentId (FK, 0..1), createdAt

**complaint_request**: id, requesterKeycloakId, targetRecruiterId (ext MS2), subject, description, status, rejectionReason, followUpId (FK, 0..1), agentId (FK, 0..1), createdAt

**complaint**: id, type, status, openedAt, closedAt, resolution, escalatedTo, complaintRequestId (FK, unique: 1 request ↔ 0..1 complaint), agentId (FK, required), followUpId (FK, 0..1)

**mediation_action**: id, complaintId (FK, required), actionType, description, actionDate, outcome, agentKeycloakId

## 3. Statuses (only these moves are allowed)

- **CompanyReview**: PENDING → PUBLISHED / REJECTED; PUBLISHED → DISPUTED → PUBLISHED / REJECTED; REJECTED → PENDING (corrected by the author)
- **CandidateRecommendation**: PENDING → APPROVED / REJECTED; APPROVED → DISPUTED → APPROVED / REJECTED
- **ComplaintRequest**: SUBMITTED → UNDER_REVIEW → APPROVED (creates the Complaint) / REJECTED (with reason)
- **Complaint**: OPEN → IN_MEDIATION (first action) → RESOLVED / ESCALATED (both set closedAt)
- **EmploymentFollowUp**: PENDING_CONFIRMATION → ACTIVE (sets hireConfirmedAt) → CLOSED; PENDING_CONFIRMATION → CLOSED (did not start)

## 4. Endpoints (implemented)

Through the gateway: `http://localhost:8080` + path. Every endpoint needs a Keycloak token, except the two marked **public**.

| Method | Path | Who |
|---|---|---|
| POST / GET / PUT | /api/agents/me | AGENT_MEDIATION (own profile) |
| GET | /api/agents?active= , /api/agents/{id} | AGENT_MEDIATION, ADMIN |
| PATCH | /api/agents/{id}/active | ADMIN |
| POST | /api/agents/{id}/transfer | ADMIN (gives the open cases to another agent) |
| POST | /api/reviews | CANDIDAT |
| GET | /api/reviews/me | CANDIDAT |
| PUT | /api/reviews/{id} | CANDIDAT (corrects their own review: waiting or refused) |
| GET | /api/reviews/company/{recruiterId} | **public** (PUBLISHED + DISPUTED, no author id) |
| GET | /api/reviews/ratings | **public** (average and number of reviews of each company, shown on the job offers) |
| GET | /api/reviews?status= , /api/reviews/{id} | AGENT_MEDIATION, ADMIN |
| POST | /api/reviews/{id}/moderate | AGENT_MEDIATION |
| POST | /api/reviews/{id}/dispute , /api/reviews/{id}/response | RECRUTEUR |
| POST | /api/recommendations | CANDIDAT, RECRUTEUR |
| GET | /api/recommendations/written | CANDIDAT, RECRUTEUR (the ones I wrote) |
| GET | /api/recommendations/me | CANDIDAT (the ones about me) |
| GET | /api/recommendations/candidate/{candidateId} | RECRUTEUR, AGENT_MEDIATION, ADMIN (APPROVED only) |
| GET | /api/recommendations?status= | AGENT_MEDIATION, ADMIN |
| POST | /api/recommendations/{id}/moderate | AGENT_MEDIATION |
| POST | /api/recommendations/{id}/dispute | CANDIDAT (about themself) |
| POST | /api/complaint-requests | CANDIDAT |
| GET | /api/complaint-requests/me | CANDIDAT |
| GET | /api/complaint-requests?status= , /{id} | AGENT_MEDIATION, ADMIN |
| POST | /api/complaint-requests/{id}/review | AGENT_MEDIATION (→ UNDER_REVIEW, she takes the case) |
| POST | /api/complaint-requests/{id}/approve | AGENT_MEDIATION (creates the Complaint, publishes complaint.opened) |
| POST | /api/complaint-requests/{id}/reject | AGENT_MEDIATION (reason required) |
| GET | /api/complaints?status= , /{id} , /{id}/actions | AGENT_MEDIATION (her cases), ADMIN (all) |
| POST | /api/complaints/{id}/actions | AGENT_MEDIATION (first action → IN_MEDIATION) |
| POST | /api/complaints/{id}/resolve , /{id}/escalate | AGENT_MEDIATION |
| POST | /api/follow-ups | AGENT_MEDIATION (also created by the application.accepted event) |
| GET | /api/follow-ups?status= , /{id} | AGENT_MEDIATION, ADMIN |
| GET | /api/follow-ups/me | CANDIDAT |
| POST | /api/follow-ups/{id}/confirm-hire , /{id}/not-started , /{id}/close | AGENT_MEDIATION |
| GET | /api/mediation/dashboard | AGENT_MEDIATION (counts of what is waiting for her) |

Errors always come back as the same JSON (`ApiError`): `timestamp, status, error, message, path, fields`. 400 = bad input, 403 = not your data, 404 = not found, 409 = forbidden status move or duplicate.

## 5. Build plan (done)

Every step added its own folder of Postman requests (with automatic tests) to `reputation-service/postman/reputation-service.postman_collection.json`.

1. ✅ Create `reputation-service` from the test-service template, check it is UP in Eureka.
2. ✅ Entities, enums and repositories (the 7 tables appear in pgAdmin).
3. ✅ Agents.
4. ✅ Company reviews (post, moderate, dispute, reply).
5. ✅ Recommendations.
6. ✅ Complaint requests → complaints → mediation actions.
7. ✅ Follow-ups.
8. ✅ RabbitMQ: listen to application.accepted, publish complaint.opened (dead-letter queue, publish after commit).
9. ✅ Nadia's dashboard, Swagger/OpenAPI, README, 34 automatic tests (`mvnw test`).

## 6. Next (integration with the team, possible improvements)

- OpenFeign to MS3 (recruiter received an application from the candidate).
- Agree the `application.accepted` message with MS3 (`EVENTS.md`).
- Outbox pattern: save the event in a table in the same transaction, a scheduled job sends it, so no event is lost if RabbitMQ is down.
- Maybe: let the RECRUTEUR answer a complaint directly (today Nadia logs a CONTACT_RECRUITER action).
