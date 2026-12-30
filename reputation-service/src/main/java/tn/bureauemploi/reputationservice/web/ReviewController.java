package tn.bureauemploi.reputationservice.web;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import tn.bureauemploi.reputationservice.dto.CompanyRating;
import tn.bureauemploi.reputationservice.dto.DisputeRequest;
import tn.bureauemploi.reputationservice.dto.RecruiterReplyRequest;
import tn.bureauemploi.reputationservice.dto.ReviewModerationRequest;
import tn.bureauemploi.reputationservice.dto.ReviewPublicResponse;
import tn.bureauemploi.reputationservice.dto.ReviewRequest;
import tn.bureauemploi.reputationservice.dto.ReviewResponse;
import tn.bureauemploi.reputationservice.dto.ReviewUpdate;
import tn.bureauemploi.reputationservice.enums.ReviewStatus;
import tn.bureauemploi.reputationservice.security.CurrentUser;
import tn.bureauemploi.reputationservice.service.ReviewService;

/**
 * Company reviews.  Through the gateway: http://localhost:8080/api/reviews
 *
 *   POST /api/reviews                          CANDIDAT          post a review (PENDING)
 *   PUT  /api/reviews/{id}                     CANDIDAT          correct my waiting or rejected review
 *   GET  /api/reviews/me                       CANDIDAT          my reviews (with Nadia's note)
 *   GET  /api/reviews/company/{recruiterId}    everyone          published reviews of a company
 *   GET  /api/reviews/ratings                  everyone          the average of each company
 *   GET  /api/reviews?status=PENDING           AGENT_MEDIATION, ADMIN   moderation queue / audit
 *   GET  /api/reviews/{id}                     AGENT_MEDIATION, ADMIN   one review, full view
 *   POST /api/reviews/{id}/moderate            AGENT_MEDIATION   APPROVE or REJECT
 *   POST /api/reviews/{id}/dispute             RECRUTEUR         contest a review of their own company
 *   POST /api/reviews/{id}/response            RECRUTEUR         public reply, own company only
 *
 * There is deliberately NO delete endpoint: nobody can make a negative review disappear.
 */
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

	private final ReviewService service;

	public ReviewController(ReviewService service) {
		this.service = service;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('CANDIDAT')")
	public ReviewResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ReviewRequest request) {
		return service.create(CurrentUser.id(jwt), CurrentUser.fullName(jwt), request);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasRole('CANDIDAT')")
	public ReviewResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody ReviewUpdate request) {
		return service.update(CurrentUser.id(jwt), id, request);
	}

	@GetMapping("/me")
	@PreAuthorize("hasRole('CANDIDAT')")
	public List<ReviewResponse> myReviews(@AuthenticationPrincipal Jwt jwt) {
		return service.myReviews(CurrentUser.id(jwt));
	}

	@GetMapping("/company/{recruiterId}")
	public List<ReviewPublicResponse> companyReviews(@PathVariable UUID recruiterId) {
		return service.companyReviews(recruiterId);   // public (see SecurityConfig): no author in the answer
	}

	@GetMapping("/ratings")
	public List<CompanyRating> ratings() {
		return service.ratings();   // public too: shown on the job offers
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('AGENT_MEDIATION','ADMIN')")
	public List<ReviewResponse> findAll(@RequestParam(required = false) ReviewStatus status) {
		return service.findAll(status);
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('AGENT_MEDIATION','ADMIN')")
	public ReviewResponse findById(@PathVariable UUID id) {
		return service.findById(id);
	}

	@PostMapping("/{id}/moderate")
	@PreAuthorize("hasRole('AGENT_MEDIATION')")
	public ReviewResponse moderate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody ReviewModerationRequest request) {
		return service.moderate(CurrentUser.id(jwt), id, request);
	}

	@PostMapping("/{id}/dispute")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public ReviewPublicResponse dispute(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody DisputeRequest request) {
		return service.dispute(CurrentUser.id(jwt), id, request);
	}

	@PostMapping("/{id}/response")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public ReviewPublicResponse reply(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@Valid @RequestBody RecruiterReplyRequest request) {
		return service.reply(CurrentUser.id(jwt), id, request);
	}
}
