package tn.bureauemploi.trainingservice.messaging;

/** The 4 events of MS4 and their RabbitMQ routing key (see EVENTS.md). */
public enum EventType {

	TRAINING_SUBMITTED("TrainingSubmitted", "training.submitted"),
	ENROLLMENT_CREATED("TrainingEnrollmentCreated", "training.enrollment-created"),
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
