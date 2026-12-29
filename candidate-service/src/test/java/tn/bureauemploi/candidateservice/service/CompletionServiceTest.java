package tn.bureauemploi.candidateservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CompletionResponse;
import tn.bureauemploi.candidateservice.entity.Candidate;
import tn.bureauemploi.candidateservice.entity.ProfileStatus;
import tn.bureauemploi.candidateservice.repository.*;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompletionServiceTest {

    @Mock CvRepository cvs;
    @Mock DiplomaRepository diplomas;
    @Mock ExperienceRepository experiences;
    @Mock CandidateSkillRepository candidateSkills;
    @Mock JobPreferenceRepository preferences;
    @InjectMocks CompletionService service;

    private Candidate candidate(boolean fullProfile) {
        Candidate c = new Candidate();
        c.setId(UUID.randomUUID());
        c.setFirstName("Ahmed");
        c.setLastName("Ben Ali");
        if (fullProfile) {
            c.setPhone("20123456");
            c.setCity("Tunis");
            c.setEducationLevel("Licence");
        }
        return c;
    }

    @Test
    void emptyProfileIsIncomplete() {
        Candidate c = candidate(false);
        CompletionResponse r = service.evaluate(c);
        assertFalse(r.complete());
        assertEquals(0, r.percentage());
        assertEquals(6, r.missing().size());
        service.refreshStatus(c);
        assertEquals(ProfileStatus.INCOMPLETE, c.getStatus());
    }

    @Test
    void fullProfileIsComplete() {
        Candidate c = candidate(true);
        when(cvs.existsByCandidateId(c.getId())).thenReturn(true);
        when(diplomas.existsByCandidateId(c.getId())).thenReturn(true);
        when(experiences.existsByCandidateId(c.getId())).thenReturn(true);
        when(candidateSkills.existsByCandidateId(c.getId())).thenReturn(true);
        when(preferences.existsByCandidateId(c.getId())).thenReturn(true);

        CompletionResponse r = service.evaluate(c);
        assertTrue(r.complete());
        assertEquals(100, r.percentage());
        assertTrue(r.missing().isEmpty());
        service.refreshStatus(c);
        assertEquals(ProfileStatus.COMPLETE, c.getStatus());
    }
}
