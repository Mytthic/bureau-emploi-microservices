package tn.bureauemploi.jobservice.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.bureauemploi.jobservice.entity.JobOffer;
import tn.bureauemploi.jobservice.entity.JobOfferStatus;

public interface JobOfferRepository extends JpaRepository<JobOffer, UUID> {
	List<JobOffer> findByStatus(JobOfferStatus status);
	List<JobOffer> findByRecruiterId(UUID recruiterId);
	List<JobOffer> findByRecruiterKeycloakUserId(UUID keycloakUserId);
}
