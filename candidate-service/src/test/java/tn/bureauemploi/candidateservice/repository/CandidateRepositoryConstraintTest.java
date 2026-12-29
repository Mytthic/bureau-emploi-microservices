package tn.bureauemploi.candidateservice.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import tn.bureauemploi.candidateservice.entity.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class CandidateRepositoryConstraintTest {

    @Autowired CandidateRepository candidates;
    @Autowired SkillRepository skills;
    @Autowired CandidateSkillRepository candidateSkills;
    @Autowired JobPreferenceRepository preferences;
    @Autowired OutboxEventRepository outboxEvents;

    private Candidate saveCandidate(UUID keycloakUserId) {
        Candidate c = new Candidate();
        c.setKeycloakUserId(keycloakUserId);
        c.setFirstName("Ahmed");
        c.setLastName("Ben Ali");
        return candidates.saveAndFlush(c);
    }

    @Test
    void uniqueKeycloakUserIdIsEnforced() {
        UUID sub = UUID.randomUUID();
        saveCandidate(sub);

        Candidate duplicate = new Candidate();
        duplicate.setKeycloakUserId(sub);
        duplicate.setFirstName("Autre");
        duplicate.setLastName("Candidat");

        assertThrows(DataIntegrityViolationException.class, () -> candidates.saveAndFlush(duplicate));
    }

    @Test
    void uniqueCandidateSkillIsEnforced() {
        Candidate c = saveCandidate(UUID.randomUUID());

        Skill skill = new Skill();
        skill.setName("Java");
        skill.setCategory("Programmation");
        skill = skills.saveAndFlush(skill);

        CandidateSkill cs1 = new CandidateSkill();
        cs1.setCandidate(c);
        cs1.setSkill(skill);
        cs1.setLevel(SkillLevel.ADVANCED);
        candidateSkills.saveAndFlush(cs1);

        CandidateSkill cs2 = new CandidateSkill();
        cs2.setCandidate(c);
        cs2.setSkill(skill);
        cs2.setLevel(SkillLevel.EXPERT);
        assertThrows(DataIntegrityViolationException.class, () -> candidateSkills.saveAndFlush(cs2));
    }

    @Test
    void singleJobPreferencePerCandidateIsEnforced() {
        Candidate c = saveCandidate(UUID.randomUUID());

        JobPreference p1 = new JobPreference();
        p1.setCandidate(c);
        p1.setDesiredPosition("Dev Java");
        p1.setContractType(ContractType.CDI);
        preferences.saveAndFlush(p1);

        JobPreference p2 = new JobPreference();
        p2.setCandidate(c);
        p2.setDesiredPosition("Tech Lead");
        p2.setContractType(ContractType.CDD);
        assertThrows(DataIntegrityViolationException.class, () -> preferences.saveAndFlush(p2));
    }

    @Test
    void outboxReturnsOnlyUnpublishedEventsOrderedByCreation() {
        OutboxEvent pending = new OutboxEvent();
        pending.setAggregateType("Candidate");
        pending.setAggregateId(UUID.randomUUID());
        pending.setEventType("CandidateProfileCreated");
        pending.setRoutingKey("candidate.profile.created");
        pending.setPayload("{}");
        pending.setCreatedAt(LocalDateTime.now().minusMinutes(1));
        outboxEvents.saveAndFlush(pending);

        OutboxEvent published = new OutboxEvent();
        published.setAggregateType("Candidate");
        published.setAggregateId(UUID.randomUUID());
        published.setEventType("CandidateProfileUpdated");
        published.setRoutingKey("candidate.profile.updated");
        published.setPayload("{}");
        published.setCreatedAt(LocalDateTime.now());
        published.setPublishedAt(LocalDateTime.now());
        outboxEvents.saveAndFlush(published);

        List<OutboxEvent> result = outboxEvents.findTop50ByPublishedAtIsNullOrderByCreatedAtAsc();
        assertEquals(1, result.size());
        assertEquals(pending.getId(), result.get(0).getId());
    }
}
