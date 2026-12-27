package tn.bureauemploi.applicationservice.controller;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import tn.bureauemploi.applicationservice.dto.ApplicationHistoryResponse;
import tn.bureauemploi.applicationservice.dto.ApplicationResponse;
import tn.bureauemploi.applicationservice.dto.CreateApplicationRequest;
import tn.bureauemploi.applicationservice.dto.UpdateApplicationRequest;
import tn.bureauemploi.applicationservice.dto.UpdateStatusRequest;
import tn.bureauemploi.applicationservice.dto.WarningRequest;
import tn.bureauemploi.applicationservice.dto.WithdrawRequest;
import tn.bureauemploi.applicationservice.entity.ApplicationCv;
import tn.bureauemploi.applicationservice.entity.ApplicationStatus;
import tn.bureauemploi.applicationservice.security.CurrentUser;
import tn.bureauemploi.applicationservice.service.ApplicationService;

/**
 * REST API of the applications (MS3 document, section 9).
 * Through the gateway: http://localhost:8080/api/applications/...
 * Every endpoint needs a Keycloak token; @PreAuthorize checks the role,
 * the service checks that the resource belongs to the user.
 */
@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

	private final ApplicationService applicationService;

	public ApplicationController(ApplicationService applicationService) {
		this.applicationService = applicationService;
	}

	// ----------------------------------------------------------------- CANDIDAT

	/** POST /api/applications (JSON, with a CV id) : submit an application (CANDIDAT). 201 Created. */
	@PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("hasRole('CANDIDAT')")
	public ResponseEntity<ApplicationResponse> submit(@Valid @RequestBody CreateApplicationRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		ApplicationResponse created = applicationService.submit(CurrentUser.id(jwt), CurrentUser.username(jwt),
				CurrentUser.fullName(jwt), request);
		return ResponseEntity.created(URI.create("/api/applications/" + created.id())).body(created);
	}

	/**
	 * POST /api/applications (multipart/form-data) : apply with the CV as a PDF (CANDIDAT). 201 Created.
	 * Fields: jobOfferId (UUID), coverLetter (optional), cv (the PDF file, 5 MB max).
	 */
	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@PreAuthorize("hasRole('CANDIDAT')")
	public ResponseEntity<ApplicationResponse> submitWithCv(@RequestParam("jobOfferId") UUID jobOfferId,
			@RequestParam(value = "coverLetter", required = false) String coverLetter,
			@RequestPart("cv") MultipartFile cv, @AuthenticationPrincipal Jwt jwt) {
		ApplicationResponse created = applicationService.submitWithCv(CurrentUser.id(jwt), CurrentUser.username(jwt),
				CurrentUser.fullName(jwt), jobOfferId, coverLetter, cv);
		return ResponseEntity.created(URI.create("/api/applications/" + created.id())).body(created);
	}

	/** GET /api/applications/me : my applications (CANDIDAT). */
	@GetMapping("/me")
	@PreAuthorize("hasRole('CANDIDAT')")
	public List<ApplicationResponse> myApplications(@AuthenticationPrincipal Jwt jwt) {
		return applicationService.findMine(CurrentUser.id(jwt));
	}

	/** POST /api/applications/{id}/withdraw : withdraw my application (CANDIDAT). Body optional: {"reason": "..."} */
	@PostMapping("/{id}/withdraw")
	@PreAuthorize("hasRole('CANDIDAT')")
	public ApplicationResponse withdraw(@PathVariable UUID id,
			@Valid @RequestBody(required = false) WithdrawRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		String reason = request == null ? null : request.reason();
		return applicationService.withdraw(id, CurrentUser.id(jwt), reason);
	}

	/** PUT /api/applications/{id} (JSON) : replace CV id + cover letter, while SUBMITTED or warned (CANDIDAT). */
	@PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
	@PreAuthorize("hasRole('CANDIDAT')")
	public ApplicationResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateApplicationRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return applicationService.update(id, CurrentUser.id(jwt), request);
	}

	/**
	 * PUT /api/applications/{id} (multipart) : new cover letter and, optionally, a new PDF (field "cv").
	 * Same rules: while SUBMITTED or warned (correcting a warned application lifts the warning).
	 */
	@PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@PreAuthorize("hasRole('CANDIDAT')")
	public ApplicationResponse updateWithCv(@PathVariable UUID id,
			@RequestParam(value = "coverLetter", required = false) String coverLetter,
			@RequestPart(value = "cv", required = false) MultipartFile cv, @AuthenticationPrincipal Jwt jwt) {
		return applicationService.updateWithCv(id, CurrentUser.id(jwt), coverLetter, cv);
	}

	/**
	 * DELETE /api/applications/{id} : delete MY application (CANDIDAT owner), except once ACCEPTED.
	 * It disappears for everybody, with its history and interviews. 204 No Content.
	 */
	@DeleteMapping("/{id}")
	@PreAuthorize("hasRole('CANDIDAT')")
	public ResponseEntity<Void> delete(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
		applicationService.deleteByCandidate(id, CurrentUser.id(jwt));
		return ResponseEntity.noContent().build();
	}

	// ----------------------------------------------------------------- RECRUTEUR

	/** GET /api/applications/received : applications in progress or accepted on MY job offers (RECRUTEUR). */
	@GetMapping("/received")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public List<ApplicationResponse> received(@AuthenticationPrincipal Jwt jwt) {
		return applicationService.findReceived(jwt.getSubject());
	}

	/** GET /api/applications/job/{jobId} : applications to my job offer (RECRUTEUR owner, or ADMIN). */
	@GetMapping("/job/{jobId}")
	@PreAuthorize("hasAnyRole('RECRUTEUR', 'ADMIN')")
	public List<ApplicationResponse> byJobOffer(@PathVariable UUID jobId,
			@AuthenticationPrincipal Jwt jwt, Authentication authentication) {
		return applicationService.findByJobOffer(jobId, jwt.getSubject(),
				CurrentUser.hasRole(authentication, "ADMIN"));
	}

	/**
	 * PATCH /api/applications/{id}/status : change the status (RECRUTEUR owner of the offer only;
	 * ADMIN supervises but does not take recruitment decisions).
	 * Body: {"status": "UNDER_REVIEW" | "SHORTLISTED" | "INTERVIEWING" | "ACCEPTED" | "REJECTED", "comment": "..."}
	 */
	@PatchMapping("/{id}/status")
	@PreAuthorize("hasRole('RECRUTEUR')")
	public ApplicationResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody UpdateStatusRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return applicationService.updateStatus(id, jwt.getSubject(), request.status(), request.comment());
	}

	// ----------------------------------------------------------------- ADMIN

	/** GET /api/applications?status=... : every application, optional status filter (ADMIN). */
	@GetMapping
	@PreAuthorize("hasRole('ADMIN')")
	public List<ApplicationResponse> all(@RequestParam(required = false) ApplicationStatus status) {
		return applicationService.findAll(status);
	}

	/**
	 * POST /api/applications/{id}/warning : put a warning with a reason (ADMIN).
	 * The recruiter no longer sees the application; the candidate can edit it (lifts the warning) or delete it.
	 */
	@PostMapping("/{id}/warning")
	@PreAuthorize("hasRole('ADMIN')")
	public ApplicationResponse warn(@PathVariable UUID id, @Valid @RequestBody WarningRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return applicationService.warn(id, jwt.getSubject(), request.reason());
	}

	/** DELETE /api/applications/{id}/warning : lift the warning (ADMIN). */
	@DeleteMapping("/{id}/warning")
	@PreAuthorize("hasRole('ADMIN')")
	public ApplicationResponse liftWarning(@PathVariable UUID id) {
		return applicationService.liftWarning(id);
	}

	// ----------------------------------------------------------------- shared

	/** GET /api/applications/{id} : one application (its candidate, the recruiter of the offer, ADMIN). */
	@GetMapping("/{id}")
	@PreAuthorize("hasAnyRole('CANDIDAT', 'RECRUTEUR', 'ADMIN')")
	public ApplicationResponse one(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt,
			Authentication authentication) {
		return applicationService.findById(id, jwt.getSubject(),
				CurrentUser.hasRole(authentication, "ADMIN"), CurrentUser.hasRole(authentication, "RECRUTEUR"));
	}

	/** GET /api/applications/{id}/cv : the CV PDF (owner candidate, recruiter of the offer, ADMIN). */
	@GetMapping("/{id}/cv")
	@PreAuthorize("hasAnyRole('CANDIDAT', 'RECRUTEUR', 'ADMIN')")
	public ResponseEntity<byte[]> cv(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt,
			Authentication authentication) {
		ApplicationCv cv = applicationService.getCv(id, jwt.getSubject(),
				CurrentUser.hasRole(authentication, "ADMIN"), CurrentUser.hasRole(authentication, "RECRUTEUR"));
		return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_PDF)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.inline().filename(cv.getFileName(), StandardCharsets.UTF_8).build().toString())
				.body(cv.getData());
	}

	/** GET /api/applications/{id}/history : status history (owner candidate, recruiter of the offer, ADMIN). */
	@GetMapping("/{id}/history")
	@PreAuthorize("hasAnyRole('CANDIDAT', 'RECRUTEUR', 'ADMIN')")
	public List<ApplicationHistoryResponse> history(@PathVariable UUID id,
			@AuthenticationPrincipal Jwt jwt, Authentication authentication) {
		return applicationService.history(id, jwt.getSubject(),
				CurrentUser.hasRole(authentication, "ADMIN"), CurrentUser.hasRole(authentication, "RECRUTEUR"));
	}
}
