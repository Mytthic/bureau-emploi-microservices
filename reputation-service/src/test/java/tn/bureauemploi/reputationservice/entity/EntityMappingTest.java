package tn.bureauemploi.reputationservice.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import tn.bureauemploi.reputationservice.enums.ComplaintRequestStatus;
import tn.bureauemploi.reputationservice.enums.ComplaintStatus;
import tn.bureauemploi.reputationservice.enums.ComplaintType;
import tn.bureauemploi.reputationservice.enums.MediationActionType;
import tn.bureauemploi.reputationservice.enums.ReviewStatus;
import tn.bureauemploi.reputationservice.repository.CompanyReviewRepository;
import tn.bureauemploi.reputationservice.repository.ComplaintRepository;
import tn.bureauemploi.reputationservice.repository.ComplaintRequestRepository;
import tn.bureauemploi.reputationservice.repository.MediationActionRepository;
import tn.bureauemploi.reputationservice.repository.MediationAgentRepository;

/**
 * Checks that the 7 tables are created and the relations work.
 * @DataJpaTest = starts only JPA with an in-memory H2 database (no Postgres needed).
 */
@DataJpaTest
class EntityMappingTest {

	@Autowired MediationAgentRepository agents;
	@Autowired CompanyReviewRepository reviews;
	@Autowired ComplaintRequestRepository requests;
	@Autowired ComplaintRepository complaints;
	@Autowired MediationActionRepository actions;

	private MediationAgent nadia() {
		MediationAgent a = new MediationAgent();
		a.setKeycloakUserId(UUID.randomUUID());
		a.setFirstName("Nadia");
		a.setLastName("Ben Salah");
		a.setSpecialty("Working conditions");
		return agents.saveAndFlush(a);
	}

	@Test
	void newReviewHasDefaultValues() {
		CompanyReview r = new CompanyReview();
		r.setRecruiterId(UUID.randomUUID());
		r.setAuthorKeycloakId(UUID.randomUUID());
		r.setRating(4);
		r.setComment("Good team, long hours");
		r = reviews.saveAndFlush(r);

		assertThat(r.getId()).isNotNull();                        // UUID generated
		assertThat(r.getStatus()).isEqualTo(ReviewStatus.PENDING); // default status
		assertThat(r.isAuthorVerified()).isFalse();
		assertThat(r.getCreatedAt()).isNotNull();                 // set by @PrePersist
	}

	@Test
	void sameCandidateCannotReviewSameCompanyTwice() {
		UUID company = UUID.randomUUID();
		UUID author = UUID.randomUUID();
		for (int i = 0; i < 2; i++) {
			CompanyReview r = new CompanyReview();
			r.setRecruiterId(company);
			r.setAuthorKeycloakId(author);
			r.setRating(3);
			if (i == 0) reviews.saveAndFlush(r);
			else assertThatThrownBy(() -> reviews.saveAndFlush(r))
					.isInstanceOf(DataIntegrityViolationException.class);
		}
	}

	@Test
	void requestComplaintAndActionsAreLinked() {
		MediationAgent agent = nadia();

		ComplaintRequest req = new ComplaintRequest();
		req.setRequesterKeycloakId(UUID.randomUUID());
		req.setTargetRecruiterId(UUID.randomUUID());
		req.setSubject("Schedule problem");
		req.setDescription("I work 12 hours a day instead of 8.");
		req.setAgent(agent);
		req = requests.saveAndFlush(req);
		assertThat(req.getStatus()).isEqualTo(ComplaintRequestStatus.SUBMITTED);

		Complaint c = new Complaint();
		c.setType(ComplaintType.WORKING_HOURS);
		c.setComplaintRequest(req);
		c.setAgent(agent);
		c = complaints.saveAndFlush(c);
		assertThat(c.getStatus()).isEqualTo(ComplaintStatus.OPEN);
		assertThat(c.getOpenedAt()).isNotNull();

		MediationAction a = new MediationAction();
		a.setComplaint(c);
		a.setActionType(MediationActionType.CONTACT_RECRUITER);
		a.setDescription("Called the company to hear their side.");
		a.setAgentKeycloakId(agent.getKeycloakUserId());
		actions.saveAndFlush(a);

		assertThat(actions.findAll()).hasSize(1);
		assertThat(actions.findAll().get(0).getComplaint().getId()).isEqualTo(c.getId());
	}

	@Test
	void oneRequestGivesAtMostOneComplaint() {
		MediationAgent agent = nadia();
		ComplaintRequest req = new ComplaintRequest();
		req.setRequesterKeycloakId(UUID.randomUUID());
		req.setTargetRecruiterId(UUID.randomUUID());
		req.setSubject("Salary");
		req.setDescription("Not paid");
		ComplaintRequest saved = requests.saveAndFlush(req);

		Complaint first = new Complaint();
		first.setType(ComplaintType.SALARY);
		first.setComplaintRequest(saved);
		first.setAgent(agent);
		complaints.saveAndFlush(first);

		Complaint second = new Complaint();
		second.setType(ComplaintType.SALARY);
		second.setComplaintRequest(saved);
		second.setAgent(agent);
		assertThatThrownBy(() -> complaints.saveAndFlush(second))
				.isInstanceOf(DataIntegrityViolationException.class);
	}
}
