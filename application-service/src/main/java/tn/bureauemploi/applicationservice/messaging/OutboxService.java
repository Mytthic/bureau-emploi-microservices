package tn.bureauemploi.applicationservice.messaging;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import tn.bureauemploi.applicationservice.client.JobOfferClient;
import tn.bureauemploi.applicationservice.client.JobServiceApi.JobOfferSummary;
import tn.bureauemploi.applicationservice.entity.Application;
import tn.bureauemploi.applicationservice.entity.Interview;
import tn.bureauemploi.applicationservice.entity.ApplicationStatus;
import tn.bureauemploi.applicationservice.entity.OutboxEvent;
import tn.bureauemploi.applicationservice.repository.OutboxEventRepository;

/**
 * Writes an event in the outbox table. MANDATORY: it must be called inside the transaction
 * of the business change, so that both are saved together (or neither).
 *
 * Naming: status ACCEPTED -> eventType "ApplicationAccepted", routing key "application.accepted".
 */
@Service
public class OutboxService {

	private final OutboxEventRepository outboxRepository;
	private final ObjectMapper objectMapper;
	private final JobOfferClient jobOffers;

	public OutboxService(OutboxEventRepository outboxRepository, ObjectMapper objectMapper, JobOfferClient jobOffers) {
		this.outboxRepository = outboxRepository;
		this.jobOffers = jobOffers;
		this.objectMapper = objectMapper;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void recordStatusChange(Application application, ApplicationStatus oldStatus, ApplicationStatus newStatus,
			String changedBy, String comment) {
		UUID eventId = UUID.randomUUID();
		LocalDateTime now = LocalDateTime.now();
		String eventType = eventType(newStatus);

		ApplicationEvent event = event(eventId, eventType, now, application, oldStatus, newStatus, changedBy, comment);

		outboxRepository.save(new OutboxEvent(eventId, application.getId(), eventType, routingKey(newStatus),
				toJson(event), now));
	}

	/** The application was deleted: event ApplicationDeleted, routing key application.deleted. */
	@Transactional(propagation = Propagation.MANDATORY)
	public void recordDeletion(Application application, String deletedBy, String comment) {
		UUID eventId = UUID.randomUUID();
		LocalDateTime now = LocalDateTime.now();
		ApplicationEvent event = event(eventId, "ApplicationDeleted", now, application, application.getStatus(), null,
				deletedBy, comment);
		outboxRepository.save(new OutboxEvent(eventId, application.getId(), "ApplicationDeleted", "application.deleted",
				toJson(event), now));
	}

	/** The admin put a warning: event ApplicationWarned, routing key application.warned. The candidate reads the reason. */
	@Transactional(propagation = Propagation.MANDATORY)
	public void recordWarning(Application application, String adminId) {
		UUID eventId = UUID.randomUUID();
		LocalDateTime now = LocalDateTime.now();
		ApplicationEvent event = event(eventId, "ApplicationWarned", now, application, application.getStatus(),
				application.getStatus(), adminId, null);
		outboxRepository.save(new OutboxEvent(eventId, application.getId(), "ApplicationWarned", "application.warned",
				toJson(event), now));
	}

	/** what = "scheduled", "confirmed"... -> eventType "InterviewScheduled", routing key "interview.scheduled". */
	@Transactional(propagation = Propagation.MANDATORY)
	public void recordInterview(Interview interview, String what) {
		UUID eventId = UUID.randomUUID();
		LocalDateTime now = LocalDateTime.now();
		String eventType = pascalCase("Interview", what.split("-"));
		Application application = interview.getApplication();
		JobOfferSummary offer = jobOffers.describe(application.getJobOfferId()).orElse(null);
		InterviewEvent event = new InterviewEvent(eventId, eventType, now, interview.getId(), application.getId(),
				application.getCandidateId(), interview.getRecruiterKeycloakId(), application.getCandidateName(),
				offer == null ? null : offer.title(),
				offer == null ? null : offer.companyName(),
				interview.getScheduledAt(), interview.getCancelledBy());
		outboxRepository.save(new OutboxEvent(eventId, interview.getId(), eventType, "interview." + what,
				toJson(event), now));
	}

	private ApplicationEvent event(UUID eventId, String eventType, LocalDateTime now, Application application,
			ApplicationStatus oldStatus, ApplicationStatus newStatus, String changedBy, String comment) {
		JobOfferSummary offer = jobOffers.describe(application.getJobOfferId()).orElse(null);
		return new ApplicationEvent(eventId, eventType, now, application.getId(), application.getCandidateId(),
				application.getJobOfferId(), oldStatus, newStatus, changedBy, comment, application.getCandidateName(),
				offer == null ? null : offer.title(),
				offer == null ? null : offer.companyName(),
				offer == null ? null : offer.recruiterId());
	}

	/** ACCEPTED -> "ApplicationAccepted", UNDER_REVIEW -> "ApplicationUnderReview" */
	static String eventType(ApplicationStatus status) {
		return pascalCase("Application", status.name().split("_"));
	}

	private static String pascalCase(String start, String... words) {
		StringBuilder sb = new StringBuilder(start);
		for (String word : words) {
			sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1).toLowerCase(Locale.ROOT));
		}
		return sb.toString();
	}

	/** ACCEPTED -> "application.accepted", UNDER_REVIEW -> "application.under-review" */
	static String routingKey(ApplicationStatus status) {
		return "application." + status.name().toLowerCase(Locale.ROOT).replace('_', '-');
	}

	private String toJson(Object event) {
		try {
			return objectMapper.writeValueAsString(event);
		} catch (JsonProcessingException e) {
			throw new IllegalStateException("Cannot serialize " + event, e);
		}
	}
}
