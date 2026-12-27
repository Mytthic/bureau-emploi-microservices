package tn.bureauemploi.trainingservice.entity;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Proof that the candidate PASSED. The PDF is drawn from this row at each download. */
@Entity
@Table(name = "certificate")
@Getter
@Setter
public class Certificate {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	/** Enrollment 1 <-> 0..1 Certificate (unique column) */
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "enrollment_id", nullable = false, unique = true, updatable = false)
	private Enrollment enrollment;

	@Column(name = "certificate_number", nullable = false, unique = true, length = 30)
	private String certificateNumber;

	@Column(name = "issue_date", nullable = false)
	private LocalDate issueDate;

	/** Name of the PDF document. */
	@Column(name = "document_ref", nullable = false)
	private String documentRef;

	/** Secret code printed on the PDF: whoever has it can check that the certificate is real. */
	@Column(name = "verification_code", nullable = false, unique = true, length = 30)
	private String verificationCode;
}
