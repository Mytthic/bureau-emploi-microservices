package tn.bureauemploi.candidateservice.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.candidateservice.entity.Candidate;
import tn.bureauemploi.candidateservice.messaging.CertificateIssuedListener.CertificateIssuedEvent;
import tn.bureauemploi.candidateservice.repository.CandidateRepository;
import tn.bureauemploi.candidateservice.repository.CertificateRepository;
import tn.bureauemploi.candidateservice.service.CandidateService;

/** The listener is called directly: no RabbitMQ needed. */
@SpringBootTest
@Transactional
class CertificateIssuedListenerTest {

	@Autowired CertificateIssuedListener listener;
	@Autowired CandidateService service;
	@Autowired CandidateRepository candidates;
	@Autowired CertificateRepository certificates;

	@Test
	void theCertificateIsInTheDossierUntilTheAccountIsDeleted() {
		UUID user = UUID.randomUUID();
		Candidate candidate = new Candidate();
		candidate.setKeycloakUserId(user);
		candidate.setFirstName("Amal");
		candidate.setLastName("Trabelsi");
		candidates.save(candidate);

		CertificateIssuedEvent event = event(user);
		listener.onCertificateIssued(event);
		listener.onCertificateIssued(event);   // same event twice

		assertThat(service.getProfileSummaryById(user).certificates()).singleElement()
				.satisfies(c -> assertThat(c.trainingTitle()).isEqualTo("Spring Boot"));
		service.eraseDossier(user);
		assertThat(certificates.existsById(event.certificateId())).isFalse();
	}

	@Test
	void aUserWithoutDossierIsIgnoredAndAnIncompleteMessageIsRefused() {
		CertificateIssuedEvent event = event(UUID.randomUUID());
		listener.onCertificateIssued(event);
		assertThat(certificates.existsById(event.certificateId())).isFalse();
		assertThatThrownBy(() -> listener.onCertificateIssued(new CertificateIssuedEvent(null, null, null, null, null)))
				.isInstanceOf(AmqpRejectAndDontRequeueException.class);
	}

	private static CertificateIssuedEvent event(UUID user) {
		return new CertificateIssuedEvent(UUID.randomUUID(), user, "Spring Boot", LocalDate.now(), "AAAA-BBBB-CCCC-DDDD");
	}
}
