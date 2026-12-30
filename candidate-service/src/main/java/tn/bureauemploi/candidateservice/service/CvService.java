package tn.bureauemploi.candidateservice.service;

import tn.bureauemploi.candidateservice.mapper.Mappers;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CvOwnershipResponse;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CvResponse;
import tn.bureauemploi.candidateservice.entity.Candidate;
import tn.bureauemploi.candidateservice.entity.Cv;
import tn.bureauemploi.candidateservice.exception.ResourceNotFoundException;
import tn.bureauemploi.candidateservice.messaging.OutboxService;
import tn.bureauemploi.candidateservice.repository.CandidateRepository;
import tn.bureauemploi.candidateservice.repository.CvRepository;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CvService {

    public record DownloadedCv(String fileName, Resource resource) {}

    private final CvRepository cvs;
    private final CandidateRepository candidates;
    private final CandidateService candidateService;
    private final CompletionService completion;
    private final FileStorageService storage;
    private final OutboxService outbox;

    @Transactional(readOnly = true)
    public List<CvResponse> list(UUID kid) {
        Candidate c = candidateService.require(kid);
        return cvs.findByCandidateIdOrderByUploadedAtDesc(c.getId()).stream().map(Mappers::toResponse).toList();
    }

    /** Le premier CV importé devient automatiquement le CV principal. */
    public CvResponse upload(UUID kid, MultipartFile file) {
        Candidate c = candidateService.require(kid);
        String storageKey = storage.store(file);
        String cleaned = StringUtils.cleanPath(file.getOriginalFilename() == null ? "cv" : file.getOriginalFilename());
        String safeFileName = StringUtils.getFilename(cleaned);
        if (safeFileName == null || safeFileName.isBlank()) {
            safeFileName = "cv";
        }
        Cv cv = new Cv();
        cv.setCandidate(c);
        cv.setFileName(safeFileName);
        cv.setStorageKey(storageKey);
        cv.setIsPrimary(!cvs.existsByCandidateId(c.getId()));
        cv.setUploadedAt(LocalDateTime.now());
        try {
            cv = cvs.save(cv);
        } catch (RuntimeException e) {
            storage.delete(storageKey);
            throw e;
        }
        completion.refreshStatus(c);
        outbox.record("Cv", cv.getId(), "CandidateCvUploaded", "candidate.cv.uploaded",
                Map.of("candidateId", c.getId(), "cvId", cv.getId(), "isPrimary", cv.getIsPrimary()));
        return Mappers.toResponse(cv);
    }

    /** Changement atomique du CV principal avec contrôle de propriété. */
    public CvResponse setPrimary(UUID kid, UUID cvId) {
        Candidate c = candidateService.require(kid);
        Cv target = cvs.findByIdAndCandidateId(cvId, c.getId())
                .orElseThrow(() -> new ResourceNotFoundException("CV not found."));
        if (Boolean.TRUE.equals(target.getIsPrimary())) {
            return Mappers.toResponse(target);
        }
        for (Cv other : cvs.findByCandidateId(c.getId())) {
            if (Boolean.TRUE.equals(other.getIsPrimary())) {
                other.setIsPrimary(false);
            }
        }
        cvs.flush(); // l'ancien principal est libéré avant de poser le nouveau (index unique partiel)
        target.setIsPrimary(true);
        outbox.record("Cv", target.getId(), "CandidatePrimaryCvChanged", "candidate.cv.primary-changed",
                Map.of("candidateId", c.getId(), "cvId", target.getId()));
        return Mappers.toResponse(target);
    }

    public void delete(UUID kid, UUID cvId) {
        Candidate c = candidateService.require(kid);
        Cv cv = cvs.findByIdAndCandidateId(cvId, c.getId())
                .orElseThrow(() -> new ResourceNotFoundException("CV not found."));
        boolean wasPrimary = Boolean.TRUE.equals(cv.getIsPrimary());
        String key = cv.getStorageKey();
        cvs.delete(cv);
        cvs.flush();
        if (wasPrimary) {
            cvs.findFirstByCandidateIdOrderByUploadedAtDesc(c.getId()).ifPresent(next -> next.setIsPrimary(true));
        }
        completion.refreshStatus(c);
        outbox.record("Cv", cvId, "CandidateCvDeleted", "candidate.cv.deleted",
                Map.of("candidateId", c.getId(), "cvId", cvId));
        storage.delete(key);
    }

    @Transactional(readOnly = true)
    public DownloadedCv download(UUID kid, UUID cvId) {
        Candidate c = candidateService.require(kid);
        Cv cv = cvs.findByIdAndCandidateId(cvId, c.getId())
                .orElseThrow(() -> new ResourceNotFoundException("CV not found."));
        return new DownloadedCv(cv.getFileName(), storage.load(cv.getStorageKey()));
    }

    /** Recruteur, médiation, admin : le CV principal du candidat. */
    @Transactional(readOnly = true)
    public DownloadedCv downloadPrimary(UUID candidateOrUserId) {
        Candidate c = candidateService.requireByAnyId(candidateOrUserId);
        Cv cv = cvs.findFirstByCandidateIdAndIsPrimaryTrue(c.getId())
                .orElseThrow(() -> new ResourceNotFoundException("This candidate has no CV."));
        return new DownloadedCv(cv.getFileName(), storage.load(cv.getStorageKey()));
    }

    /** MS3 : récupère le contenu du CV choisi pour figer la version soumise avec la candidature. */
    @Transactional(readOnly = true)
    public DownloadedCv contentForService(UUID candidateId, UUID cvId) {
        Cv cv = cvs.findByIdAndCandidateId(cvId, candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("CV not found for this candidate."));
        return new DownloadedCv(cv.getFileName(), storage.load(cv.getStorageKey()));
    }

    /** Utilisé par MS3 : le CV sélectionné appartient-il bien à ce candidat ? */
    @Transactional(readOnly = true)
    public CvOwnershipResponse checkOwnership(UUID candidateId, UUID cvId) {
        if (!candidates.existsById(candidateId)) {
            throw new ResourceNotFoundException("Candidate not found.");
        }
        return new CvOwnershipResponse(candidateId, cvId, cvs.existsByIdAndCandidateId(cvId, candidateId));
    }
}
