package tn.bureauemploi.candidateservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CvOwnershipResponse;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CvResponse;
import tn.bureauemploi.candidateservice.entity.Candidate;
import tn.bureauemploi.candidateservice.entity.Cv;
import tn.bureauemploi.candidateservice.exception.ResourceNotFoundException;
import tn.bureauemploi.candidateservice.messaging.OutboxService;
import tn.bureauemploi.candidateservice.repository.CandidateRepository;
import tn.bureauemploi.candidateservice.repository.CvRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CvServiceTest {

    @Mock CvRepository cvs;
    @Mock CandidateRepository candidates;
    @Mock CandidateService candidateService;
    @Mock CompletionService completion;
    @Mock FileStorageService storage;
    @Mock OutboxService outbox;
    @InjectMocks CvService service;

    private final UUID kid = UUID.randomUUID();
    private final Candidate candidate = new Candidate();

    private Cv cv(boolean primary) {
        Cv cv = new Cv();
        cv.setId(UUID.randomUUID());
        cv.setCandidate(candidate);
        cv.setIsPrimary(primary);
        return cv;
    }

    @Test
    void firstUploadedCvBecomesPrimaryAutomatically() {
        candidate.setId(UUID.randomUUID());
        MockMultipartFile file = new MockMultipartFile("file", "C:\\fakepath\\cv-java.pdf",
                "application/pdf", "pdf".getBytes());
        when(candidateService.require(kid)).thenReturn(candidate);
        when(storage.store(file)).thenReturn("stored-key.pdf");
        when(cvs.existsByCandidateId(candidate.getId())).thenReturn(false);
        when(cvs.save(any(Cv.class))).thenAnswer(inv -> {
            Cv saved = inv.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        CvResponse res = service.upload(kid, file);

        assertTrue(res.isPrimary());
        assertEquals("cv-java.pdf", res.fileName());
        verify(completion).refreshStatus(candidate);
        verify(outbox).record(eq("Cv"), eq(res.id()), eq("CandidateCvUploaded"), eq("candidate.cv.uploaded"), any());
    }

    @Test
    void uploadDeletesStoredFileIfPersistenceFails() {
        candidate.setId(UUID.randomUUID());
        MockMultipartFile file = new MockMultipartFile("file", "cv.pdf", "application/pdf", "pdf".getBytes());
        when(candidateService.require(kid)).thenReturn(candidate);
        when(storage.store(file)).thenReturn("orphan-key.pdf");
        when(cvs.existsByCandidateId(candidate.getId())).thenReturn(true);
        when(cvs.save(any(Cv.class))).thenThrow(new RuntimeException("DB error"));

        assertThrows(RuntimeException.class, () -> service.upload(kid, file));
        verify(storage).delete("orphan-key.pdf");
    }

    @Test
    void setPrimaryMovesThePrimaryFlagAndFlushesBetween() {
        candidate.setId(UUID.randomUUID());
        Cv old = cv(true);
        Cv target = cv(false);
        when(candidateService.require(kid)).thenReturn(candidate);
        when(cvs.findByIdAndCandidateId(target.getId(), candidate.getId())).thenReturn(Optional.of(target));
        when(cvs.findByCandidateId(candidate.getId())).thenReturn(List.of(old, target));

        service.setPrimary(kid, target.getId());

        assertFalse(old.getIsPrimary());
        assertTrue(target.getIsPrimary());
        verify(cvs).flush();
        verify(outbox).record(eq("Cv"), eq(target.getId()), eq("CandidatePrimaryCvChanged"),
                eq("candidate.cv.primary-changed"), any());
    }

    @Test
    void setPrimaryRejectsCvOfAnotherCandidate() {
        candidate.setId(UUID.randomUUID());
        UUID foreignCv = UUID.randomUUID();
        when(candidateService.require(kid)).thenReturn(candidate);
        when(cvs.findByIdAndCandidateId(foreignCv, candidate.getId())).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.setPrimary(kid, foreignCv));
    }

    @Test
    void deletingPrimaryCvPromotesMostRecentRemainingCv() {
        candidate.setId(UUID.randomUUID());
        Cv primary = cv(true);
        primary.setStorageKey("key-1.pdf");
        Cv fallback = cv(false);
        when(candidateService.require(kid)).thenReturn(candidate);
        when(cvs.findByIdAndCandidateId(primary.getId(), candidate.getId())).thenReturn(Optional.of(primary));
        when(cvs.findFirstByCandidateIdOrderByUploadedAtDesc(candidate.getId())).thenReturn(Optional.of(fallback));

        service.delete(kid, primary.getId());

        assertTrue(fallback.getIsPrimary());
        verify(cvs).delete(primary);
        verify(cvs).flush();
        verify(storage).delete("key-1.pdf");
        verify(completion).refreshStatus(candidate);
    }

    @Test
    void checkOwnershipReturnsTrueOnlyWhenCvBelongsToCandidate() {
        UUID candidateId = UUID.randomUUID();
        UUID cvId = UUID.randomUUID();
        when(candidates.existsById(candidateId)).thenReturn(true);
        when(cvs.existsByIdAndCandidateId(cvId, candidateId)).thenReturn(true);

        CvOwnershipResponse res = service.checkOwnership(candidateId, cvId);
        assertTrue(res.owned());

        when(candidates.existsById(candidateId)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> service.checkOwnership(candidateId, cvId));
    }
}
