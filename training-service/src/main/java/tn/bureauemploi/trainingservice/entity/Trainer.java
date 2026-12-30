package tn.bureauemploi.trainingservice.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Business profile of a FORMATEUR, linked to the Keycloak account by keycloakUserId. */
@Entity
@Table(name = "trainer")
@Getter
@Setter
public class Trainer {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "keycloak_user_id", nullable = false, unique = true, updatable = false)
	private UUID keycloakUserId;

	@Column(name = "first_name", nullable = false, length = 100)
	private String firstName;

	@Column(name = "last_name", nullable = false, length = 100)
	private String lastName;

	@Column(nullable = false, length = 150)
	private String specialty;

	@Column(length = 255)
	private String qualification;

	/** The admin can deactivate a trainer: they can still read, but no longer manage anything. */
	@Column(nullable = false)
	private boolean active = true;

	/** FALSE when the account is blocked or deleted in user-service (MS0). */
	@Column(name = "account_active", nullable = false)
	private boolean accountActive = true;

	/** Not available: the trainings leave the catalogue and nobody can enroll. */
	public boolean isAvailable() {
		return active && accountActive;
	}

	public String fullName() {
		return firstName + " " + lastName;
	}
}
