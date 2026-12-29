package tn.bureauemploi.applicationservice.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * The CV (PDF) sent with an application: the frozen version of the submitted CV.
 * Kept in its own table so that the lists of applications never load the file itself.
 * Its id is the application's cvId.
 */
@Entity
@Table(name = "application_cvs")
public class ApplicationCv {

	@Id
	private UUID id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "application_id", nullable = false, unique = true)
	private Application application;

	@Column(name = "file_name", nullable = false, length = 255)
	private String fileName;

	@Column(name = "content_type", nullable = false, length = 100)
	private String contentType;

	@Column(name = "size_bytes", nullable = false)
	private long sizeBytes;

	/** SHA-256 fingerprint of the file (64 hex characters). */
	@Column(name = "sha256", nullable = false, length = 64)
	private String sha256;

	/** The PDF itself (PostgreSQL bytea). */
	@JdbcTypeCode(SqlTypes.VARBINARY)
	@Column(name = "data", nullable = false)
	private byte[] data;

	@Column(name = "uploaded_at", nullable = false)
	private LocalDateTime uploadedAt;

	protected ApplicationCv() {
		// for JPA
	}

	public ApplicationCv(UUID id, Application application) {
		this.id = id;
		this.application = application;
	}

	/** Puts (or replaces) the file content. */
	public void setFile(String fileName, String contentType, byte[] data, String sha256) {
		this.fileName = fileName;
		this.contentType = contentType;
		this.data = data;
		this.sizeBytes = data.length;
		this.sha256 = sha256;
		this.uploadedAt = LocalDateTime.now();
	}

	public UUID getId() { return id; }
	public Application getApplication() { return application; }
	public String getFileName() { return fileName; }
	public String getContentType() { return contentType; }
	public long getSizeBytes() { return sizeBytes; }
	public String getSha256() { return sha256; }
	public byte[] getData() { return data; }
	public LocalDateTime getUploadedAt() { return uploadedAt; }
}
