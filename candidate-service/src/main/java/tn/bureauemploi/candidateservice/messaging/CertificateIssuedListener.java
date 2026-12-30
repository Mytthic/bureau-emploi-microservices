package tn.bureauemploi.candidateservice.messaging;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.candidateservice.entity.Certificate;
import tn.bureauemploi.candidateservice.repository.CandidateRepository;
import tn.bureauemploi.candidateservice.repository.CertificateRepository;

/**
 * Listens to "certificate.issued", sent by training-service (MS4): the certificate appears in the dossier,
 * so the recruiters see it.
 */
@Component
public class CertificateIssuedListener {

	/** The fields we use. candidateId = the Keycloak id of the candidate. */
	public record CertificateIssuedEvent(UUID certificateId, UUID candidateId, String trainingTitle,
			LocalDate issueDate, String verificationCode) {
	}

	private final CandidateRepository candidates;
	private final CertificateRepository certificates;

	public CertificateIssuedListener(CandidateRepository candidates, CertificateRepository certificates) {
		this.candidates = candidates;
		this.certificates = certificates;
	}

	@RabbitListener(bindings = @QueueBinding(
			value = @Queue(name = "candidate.certificate-issued.queue", durable = "true"),
			exchange = @Exchange(name = "bureau.exchange", type = "topic"),
			key = "certificate.issued"))
	@Transactional
	public void onCertificateIssued(CertificateIssuedEvent event) {
		if (event.certificateId() == null || event.candidateId() == null || event.trainingTitle() == null
				|| event.issueDate() == null || event.verificationCode() == null) {
			throw new AmqpRejectAndDontRequeueException("The certificate is not complete");
		}
		if (certificates.existsById(event.certificateId())) {
			return;   // the same event can be delivered twice
		}
		candidates.findByKeycloakUserId(event.candidateId()).ifPresent(candidate -> {
			Certificate certificate = new Certificate();
			certificate.setId(event.certificateId());
			certificate.setCandidate(candidate);
			certificate.setTrainingTitle(event.trainingTitle());
			certificate.setIssueDate(event.issueDate());
			certificate.setVerificationCode(event.verificationCode());
			certificates.save(certificate);
		});
	}
}
