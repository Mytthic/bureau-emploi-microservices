package tn.bureauemploi.candidateservice.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import tn.bureauemploi.candidateservice.entity.Candidate;
import tn.bureauemploi.candidateservice.entity.CandidateSkill;
import tn.bureauemploi.candidateservice.entity.ContractType;
import tn.bureauemploi.candidateservice.entity.Diploma;
import tn.bureauemploi.candidateservice.entity.Experience;
import tn.bureauemploi.candidateservice.entity.JobPreference;
import tn.bureauemploi.candidateservice.entity.Skill;
import tn.bureauemploi.candidateservice.entity.SkillLevel;
import tn.bureauemploi.candidateservice.exception.ResourceNotFoundException;
import tn.bureauemploi.candidateservice.messaging.UserDeletedListener.UserDeletedEvent;
import tn.bureauemploi.candidateservice.repository.CandidateRepository;
import tn.bureauemploi.candidateservice.repository.CvRepository;
import tn.bureauemploi.candidateservice.service.CvService;
import tn.bureauemploi.candidateservice.service.FileStorageService;

/** The listener is called directly: no RabbitMQ needed. */
@SpringBootTest
@Transactional
class UserDeletedListenerTest {

	@Autowired UserDeletedListener listener;
	@Autowired CandidateRepository candidates;
	@Autowired CvRepository cvs;
	@Autowired CvService cvService;
	@Autowired FileStorageService storage;
	@Autowired EntityManager db;

	@Test
	void theWholeDossierIsErasedButNotTheOneOfSomebodyElse() {
		Candidate deleted = fullDossier();
		Candidate other = fullDossier();
		String file = cvs.findByCandidateId(deleted.getId()).get(0).getStorageKey();
		String otherFile = cvs.findByCandidateId(other.getId()).get(0).getStorageKey();

		listener.onUserDeleted(new UserDeletedEvent(deleted.getKeycloakUserId()));
		listener.onUserDeleted(new UserDeletedEvent(deleted.getKeycloakUserId()));   // same event twice

		assertThat(candidates.findByKeycloakUserId(deleted.getKeycloakUserId())).isEmpty();
		for (String part : List.of("Cv", "Diploma", "Experience", "CandidateSkill", "JobPreference")) {
			assertThat(count(part, deleted)).as(part).isZero();
			assertThat(count(part, other)).as(part + " of the other candidate").isEqualTo(1);
		}
		assertThatThrownBy(() -> storage.load(file)).isInstanceOf(ResourceNotFoundException.class);
		assertThat(storage.load(otherFile).exists()).isTrue();
		storage.delete(otherFile);
	}

	@Test
	void anotherUserIsIgnoredAndAnEmptyMessageIsRefused() {
		listener.onUserDeleted(new UserDeletedEvent(UUID.randomUUID()));
		assertThatThrownBy(() -> listener.onUserDeleted(new UserDeletedEvent(null)))
				.isInstanceOf(AmqpRejectAndDontRequeueException.class);
	}

	private long count(String part, Candidate candidate) {
		return db.createQuery("select count(p) from " + part + " p where p.candidate.id = :id", Long.class)
				.setParameter("id", candidate.getId()).getSingleResult();
	}

	private Candidate fullDossier() {
		Candidate candidate = new Candidate();
		candidate.setKeycloakUserId(UUID.randomUUID());
		candidate.setFirstName("Amal");
		candidate.setLastName("Trabelsi");
		candidate.setPhone("20123456");
		db.persist(candidate);

		Diploma diploma = new Diploma();
		diploma.setCandidate(candidate);
		diploma.setTitle("Licence");
		diploma.setInstitution("ISI");
		diploma.setGraduationYear(2024);
		db.persist(diploma);

		Experience experience = new Experience();
		experience.setCandidate(candidate);
		experience.setPosition("Developer");
		experience.setCompany("Test");
		experience.setStartDate(LocalDate.of(2024, 1, 1));
		db.persist(experience);

		Skill skill = new Skill();
		skill.setName(UUID.randomUUID().toString());
		db.persist(skill);
		CandidateSkill candidateSkill = new CandidateSkill();
		candidateSkill.setCandidate(candidate);
		candidateSkill.setSkill(skill);
		candidateSkill.setLevel(SkillLevel.values()[0]);
		db.persist(candidateSkill);

		JobPreference preference = new JobPreference();
		preference.setCandidate(candidate);
		preference.setDesiredPosition("Developer");
		preference.setContractType(ContractType.values()[0]);
		db.persist(preference);

		cvService.upload(candidate.getKeycloakUserId(),
				new MockMultipartFile("file", "cv.pdf", "application/pdf", "%PDF-1.4 test".getBytes()));
		return candidate;
	}
}
