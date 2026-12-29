package tn.bureauemploi.trainingservice.service;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.trainingservice.dto.CertificateFile;
import tn.bureauemploi.trainingservice.dto.CertificateResponse;
import tn.bureauemploi.trainingservice.dto.VerificationResponse;
import tn.bureauemploi.trainingservice.entity.Certificate;
import tn.bureauemploi.trainingservice.entity.Enrollment;
import tn.bureauemploi.trainingservice.enums.FinalResult;
import tn.bureauemploi.trainingservice.exception.ConflictException;
import tn.bureauemploi.trainingservice.exception.ForbiddenException;
import tn.bureauemploi.trainingservice.exception.NotFoundException;
import tn.bureauemploi.trainingservice.mapper.TrainingMapper;
import tn.bureauemploi.trainingservice.messaging.OutboxService;
import tn.bureauemploi.trainingservice.repository.CertificateRepository;
import tn.bureauemploi.trainingservice.security.CurrentUser;

/** Certificates: at most one per enrollment, and only after the result PASSED. */
@Service
@Transactional
public class CertificateService {

	/** No 0/O and no 1/I: the code is printed on paper and typed by hand. */
	private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
	private static final SecureRandom RANDOM = new SecureRandom();

	private final CertificateRepository certificates;
	private final EnrollmentService enrollmentService;
	private final SessionService sessionService;
	private final CertificatePdf pdf;
	private final OutboxService outbox;

	public CertificateService(CertificateRepository certificates, EnrollmentService enrollmentService,
			SessionService sessionService, CertificatePdf pdf, OutboxService outbox) {
		this.certificates = certificates;
		this.enrollmentService = enrollmentService;
		this.sessionService = sessionService;
		this.pdf = pdf;
		this.outbox = outbox;
	}

	/** The trainer who runs the session, or an ADMIN. */
	public CertificateResponse issue(UUID enrollmentId, CurrentUser user) {
		Enrollment enrollment = enrollmentService.get(enrollmentId);
		if (!user.admin()) {
			sessionService.requireRunBy(enrollment.getSession(), user);
		}
		if (enrollment.getFinalResult() != FinalResult.PASSED) {
			throw new ConflictException("A certificate needs the final result PASSED");
		}
		if (certificates.existsByEnrollmentId(enrollmentId)) {
			throw new ConflictException("The certificate of this enrollment already exists");
		}
		LocalDate today = LocalDate.now();
		Certificate certificate = new Certificate();
		certificate.setEnrollment(enrollment);
		certificate.setIssueDate(today);
		certificate.setCertificateNumber("BE-" + today.getYear() + "-" + randomCode(8));
		certificate.setVerificationCode(
				String.join("-", randomCode(4), randomCode(4), randomCode(4), randomCode(4)));
		certificate.setDocumentRef("attestation-" + certificate.getCertificateNumber() + ".pdf");
		certificate = certificates.save(certificate);
		outbox.certificateIssued(certificate);
		return TrainingMapper.toResponse(certificate);
	}

	@Transactional(readOnly = true)
	public List<CertificateResponse> findMine(UUID candidateId) {
		return certificates.findByEnrollmentCandidateIdOrderByIssueDateDesc(candidateId).stream()
				.map(TrainingMapper::toResponse).toList();
	}

	/** The candidate who earned it, the trainer who runs the session, or an ADMIN. */
	@Transactional(readOnly = true)
	public CertificateFile download(UUID id, CurrentUser user) {
		Certificate certificate = certificates.findById(id)
				.orElseThrow(() -> new NotFoundException("Certificate not found"));
		Enrollment enrollment = certificate.getEnrollment();
		boolean allowed = user.admin() || enrollment.getCandidateId().equals(user.id())
				|| enrollment.getSession().getTrainer().getKeycloakUserId().equals(user.id());
		if (!allowed) {
			throw new ForbiddenException("This certificate belongs to someone else");
		}
		return new CertificateFile(certificate.getDocumentRef(), pdf.render(certificate));
	}

	/** "Is this certificate real?" Answers only what is already printed on the document. */
	@Transactional(readOnly = true)
	public VerificationResponse verify(String verificationCode) {
		return certificates.findByVerificationCode(verificationCode.trim().toUpperCase(Locale.ROOT))
				.map(TrainingMapper::toVerification)
				.orElseThrow(() -> new NotFoundException("No certificate has this verification code"));
	}

	private static String randomCode(int length) {
		StringBuilder code = new StringBuilder(length);
		for (int i = 0; i < length; i++) {
			code.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
		}
		return code.toString();
	}
}
