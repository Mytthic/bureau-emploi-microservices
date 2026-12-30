package tn.bureauemploi.reputationservice.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A mediation agent (e.g. Nadia). Table: mediation_agent.
 *
 * The login, password and role AGENT_MEDIATION live in Keycloak (MS0).
 * Here we only keep the "professional profile" and link it to Keycloak with keycloakUserId.
 */
@Entity
@Table(name = "mediation_agent")
@Getter @Setter @NoArgsConstructor   // Lombok writes the getters, setters and empty constructor
public class MediationAgent {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)   // the id is generated automatically
	private UUID id;

	/** = the "sub" of the Keycloak token. One Keycloak account = at most one agent profile. */
	@Column(nullable = false, unique = true)
	private UUID keycloakUserId;

	@Column(nullable = false)
	private String firstName;

	@Column(nullable = false)
	private String lastName;

	/** e.g. "Working conditions", "Discrimination"... */
	private String specialty;

	/** False when the account was deleted, blocked, or is no longer a mediation agent (event of MS0). */
	@Column(nullable = false, columnDefinition = "boolean default true not null")
	private boolean accountActive = true;

	/** An inactive agent can no longer be assigned new cases (ADMIN can switch it). */
	@Column(nullable = false)
	private boolean active = true;
}
