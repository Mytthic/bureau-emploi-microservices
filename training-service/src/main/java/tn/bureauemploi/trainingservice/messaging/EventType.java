package tn.bureauemploi.trainingservice.messaging;

/** The events of MS4 and their RabbitMQ routing key (see EVENTS.md). */
public enum EventType {

	TRAINER_ACTIVATED("TrainerActivated", "trainer.activated"),
	TRAINER_DEACTIVATED("TrainerDeactivated", "trainer.deactivated"),
	TRAINING_SUBMITTED("TrainingSubmitted", "training.submitted"),
	TRAINING_APPROVED("TrainingApproved", "training.approved"),
	TRAINING_REJECTED("TrainingRejected", "training.rejected"),
	TRAINING_ARCHIVED("TrainingArchived", "training.archived"),
	SESSION_ASSIGNED("TrainingSessionAssigned", "training.session-assigned"),
	SESSION_CHANGED("TrainingSessionChanged", "training.session-changed"),
	SESSION_STARTED("TrainingSessionStarted", "training.session-started"),
	SESSION_CANCELLED("TrainingSessionCancelled", "training.session-cancelled"),
	ENROLLMENT_CREATED("TrainingEnrollmentCreated", "training.enrollment-created"),
	ENROLLMENT_CANCELLED("TrainingEnrollmentCancelled", "training.enrollment-cancelled"),
	TRAINING_COMPLETED("TrainingCompleted", "training.completed"),
	CERTIFICATE_ISSUED("CertificateIssued", "certificate.issued");

	private final String eventName;
	private final String routingKey;

	EventType(String eventName, String routingKey) {
		this.eventName = eventName;
		this.routingKey = routingKey;
	}

	public String eventName() {
		return eventName;
	}

	public String routingKey() {
		return routingKey;
	}
}
