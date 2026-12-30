package tn.bureauemploi.candidateservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.*;
import tn.bureauemploi.candidateservice.entity.*;
import tn.bureauemploi.candidateservice.exception.BadRequestException;
import tn.bureauemploi.candidateservice.exception.ConflictException;
import tn.bureauemploi.candidateservice.messaging.OutboxService;
import tn.bureauemploi.candidateservice.repository.*;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CandidateServiceTest {

    @Mock CandidateRepository candidates;
    @Mock CvRepository cvs;
    @Mock DiplomaRepository diplomas;
    @Mock ExperienceRepository experiences;
    @Mock SkillRepository skills;
    @Mock CandidateSkillRepository candidateSkills;
    @Mock JobPreferenceRepository preferences;
    @Mock CompletionService completion;
    @Mock OutboxService outbox;
    @InjectMocks CandidateService service;

    private final UUID kid = UUID.randomUUID();

    private Candidate existingCandidate() {
        Candidate c = new Candidate();
        c.setId(UUID.randomUUID());
        c.setKeycloakUserId(kid);
        c.setFirstName("Ahmed");
        c.setLastName("Ben Ali");
        return c;
    }

    @Test
    void createProfilePersistsCandidateAndRecordsOutboxEvent() {
        when(candidates.existsByKeycloakUserId(kid)).thenReturn(false);
        when(candidates.save(any(Candidate.class))).thenAnswer(inv -> {
            Candidate c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        CandidateResponse res = service.create(kid, new CandidateRequest(" Ahmed ", " Ben Ali ", "20123456", "Tunis", "Licence"));

        assertEquals("Ahmed", res.firstName());
        assertEquals("Ben Ali", res.lastName());
        assertEquals(kid, res.keycloakUserId());
        verify(completion).refreshStatus(any(Candidate.class));
        verify(outbox).record(eq("Candidate"), eq(res.id()), eq("CandidateProfileCreated"),
                eq("candidate.profile.created"), any());
    }

    @Test
    void createDuplicateProfileThrowsConflict() {
        when(candidates.existsByKeycloakUserId(kid)).thenReturn(true);
        assertThrows(ConflictException.class,
                () -> service.create(kid, new CandidateRequest("Ahmed", "Ben Ali", null, null, null)));
    }

    @Test
    void experienceRejectsEndDateBeforeStartDate() {
        Candidate c = existingCandidate();
        when(candidates.findByKeycloakUserId(kid)).thenReturn(Optional.of(c));

        ExperienceRequest invalid = new ExperienceRequest("Stagiaire", "Acme",
                LocalDate.of(2025, 6, 1), LocalDate.of(2025, 5, 1), "Stage");

        assertThrows(BadRequestException.class, () -> service.addExperience(kid, invalid));
    }

    @Test
    void addSkillRejectsDuplicateSkillForSameCandidate() {
        Candidate c = existingCandidate();
        Skill s = new Skill();
        s.setId(UUID.randomUUID());
        s.setName("Java");
        when(candidates.findByKeycloakUserId(kid)).thenReturn(Optional.of(c));
        when(skills.findFirstByNameIgnoreCase("java")).thenReturn(Optional.of(s));
        when(candidateSkills.existsByCandidateIdAndSkillId(c.getId(), s.getId())).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.addSkill(kid, new CandidateSkillRequest(" java ", SkillLevel.INTERMEDIATE, 2)));
        verify(skills, never()).save(any());
    }

    @Test
    void addSkillCreatesASkillThatNobodyHasYet() {
        when(candidates.findByKeycloakUserId(kid)).thenReturn(Optional.of(existingCandidate()));
        when(skills.findFirstByNameIgnoreCase("Solar panels")).thenReturn(Optional.empty());
        when(skills.save(any(Skill.class))).thenAnswer(inv -> inv.getArgument(0));
        when(candidateSkills.save(any(CandidateSkill.class))).thenAnswer(inv -> inv.getArgument(0));

        CandidateSkillResponse res = service.addSkill(kid,
                new CandidateSkillRequest(" Solar   panels ", SkillLevel.BEGINNER, null));

        assertEquals("Solar panels", res.skill().name());
    }

    @Test
    void savePreferencesUpsertsSinglePreferenceAndRecordsOutbox() {
        Candidate c = existingCandidate();
        when(candidates.findByKeycloakUserId(kid)).thenReturn(Optional.of(c));
        when(preferences.findByCandidateId(c.getId())).thenReturn(Optional.empty());
        when(preferences.save(any(JobPreference.class))).thenAnswer(inv -> {
            JobPreference p = inv.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });

        JobPreferenceResponse res = service.savePreferences(kid,
                new JobPreferenceRequest("Développeur Java", "Tunis", ContractType.CDI, true));

        assertEquals(ContractType.CDI, res.contractType());
        assertTrue(res.remoteAccepted());
        verify(completion).refreshStatus(c);
        verify(outbox).record(eq("Candidate"), eq(c.getId()), eq("CandidatePreferencesUpdated"),
                eq("candidate.preferences.updated"), any());
    }
}
