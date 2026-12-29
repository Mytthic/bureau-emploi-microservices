package tn.bureauemploi.trainingservice.mapper;

import java.util.UUID;

import tn.bureauemploi.trainingservice.dto.CertificateResponse;
import tn.bureauemploi.trainingservice.dto.EnrollmentResponse;
import tn.bureauemploi.trainingservice.dto.SessionResponse;
import tn.bureauemploi.trainingservice.dto.TrainerResponse;
import tn.bureauemploi.trainingservice.dto.TrainingResponse;
import tn.bureauemploi.trainingservice.dto.VerificationResponse;
import tn.bureauemploi.trainingservice.entity.Certificate;
import tn.bureauemploi.trainingservice.entity.Enrollment;
import tn.bureauemploi.trainingservice.entity.Trainer;
import tn.bureauemploi.trainingservice.entity.Training;
import tn.bureauemploi.trainingservice.entity.TrainingSession;

/** Entity -> DTO. The API never returns the entities themselves. */
public final class TrainingMapper {

	private TrainingMapper() {
	}

	public static TrainerResponse toResponse(Trainer t) {
		return new TrainerResponse(t.getId(), t.getKeycloakUserId(), t.getFirstName(), t.getLastName(),
				t.getSpecialty(), t.getQualification(), t.isActive());
	}

	public static TrainingResponse toResponse(Training t) {
		return new TrainingResponse(t.getId(), t.getTitle(), t.getDescription(), t.getCategory(),
				t.getDurationHours(), t.getPrerequisites(), t.getStatus(), t.getTrainer().getId(),
				t.getTrainer().fullName(), t.getCreatedAt());
	}

	public static SessionResponse toResponse(TrainingSession s, long seatsTaken) {
		int taken = (int) seatsTaken;
		return new SessionResponse(s.getId(), s.getTraining().getId(), s.getTraining().getTitle(),
				s.getTrainer().getId(), s.getTrainer().fullName(), s.getStartDate(), s.getEndDate(),
				s.getCapacity(), taken, s.getCapacity() - taken, s.getLocation(), s.getMode(), s.getStatus());
	}

	public static EnrollmentResponse toResponse(Enrollment e, UUID certificateId) {
		TrainingSession s = e.getSession();
		return new EnrollmentResponse(e.getId(), s.getId(), s.getTraining().getId(), s.getTraining().getTitle(),
				s.getStartDate(), s.getEndDate(), e.getCandidateId(), e.getCandidateName(), e.getEnrollmentDate(),
				e.getStatus(), e.getProgressPercentage(), e.getFinalResult(), certificateId);
	}

	public static CertificateResponse toResponse(Certificate c) {
		Enrollment e = c.getEnrollment();
		return new CertificateResponse(c.getId(), e.getId(), c.getCertificateNumber(), c.getIssueDate(),
				c.getDocumentRef(), c.getVerificationCode(), e.getSession().getTraining().getTitle(),
				e.getCandidateName());
	}

	public static VerificationResponse toVerification(Certificate c) {
		Enrollment e = c.getEnrollment();
		Training t = e.getSession().getTraining();
		return new VerificationResponse(true, c.getCertificateNumber(), c.getIssueDate(), e.getCandidateName(),
				t.getTitle(), t.getDurationHours());
	}
}
