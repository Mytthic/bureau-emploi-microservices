package tn.bureauemploi.reputationservice.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import tn.bureauemploi.reputationservice.dto.CompanyRating;
import tn.bureauemploi.reputationservice.entity.CompanyReview;
import tn.bureauemploi.reputationservice.enums.ReviewStatus;

/** Database access for CompanyReview. Spring writes the SQL from the method names. */
public interface CompanyReviewRepository extends JpaRepository<CompanyReview, UUID> {

	/** Has this candidate already reviewed this company? */
	boolean existsByRecruiterIdAndAuthorKeycloakId(UUID recruiterId, UUID authorKeycloakId);

	/** Reviews of one company with some statuses (e.g. PUBLISHED + DISPUTED), newest first. */
	List<CompanyReview> findByRecruiterIdAndStatusInOrderByCreatedAtDesc(UUID recruiterId,
			Collection<ReviewStatus> statuses);

	/** "My reviews" for a candidate, newest first. */
	List<CompanyReview> findByAuthorKeycloakIdOrderByCreatedAtDesc(UUID authorKeycloakId);

	/** Moderation queue: oldest first, so nothing waits forever. */
	List<CompanyReview> findByStatusOrderByCreatedAtAsc(ReviewStatus status);

	List<CompanyReview> findAllByOrderByCreatedAtDesc();

	/** The average of each company, only with these statuses (the visible reviews). */
	@Query("""
			select new tn.bureauemploi.reputationservice.dto.CompanyRating(r.recruiterId, avg(r.rating), count(r))
			from CompanyReview r where r.status in :statuses group by r.recruiterId""")
	List<CompanyRating> ratings(@Param("statuses") Collection<ReviewStatus> statuses);

	/** For the dashboard: how many reviews wait for a decision (PENDING + DISPUTED). */
	long countByStatusIn(Collection<ReviewStatus> statuses);
}
