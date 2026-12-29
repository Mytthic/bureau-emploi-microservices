package tn.bureauemploi.jobservice.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "recruiters")
public class Recruiter {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, unique = true)
	private UUID keycloakUserId;
	@Column(nullable = false)
	private String firstName;
	@Column(nullable = false)
	private String lastName;
	@Column(nullable = false)
	private String companyName;
	@Column(nullable = false, unique = true)
	private String registrationNumber;
	@Column(nullable = false)
	private String companySector;
	@Column(nullable = false)
	private String address;
	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private VerificationStatus verificationStatus = VerificationStatus.PENDING;

	@OneToMany(mappedBy = "recruiter")
	private List<JobOffer> offers = new ArrayList<>();

	public UUID getId() { return id; }
	public void setId(UUID id) { this.id = id; }
	public UUID getKeycloakUserId() { return keycloakUserId; }
	public void setKeycloakUserId(UUID keycloakUserId) { this.keycloakUserId = keycloakUserId; }
	public String getFirstName() { return firstName; }
	public void setFirstName(String firstName) { this.firstName = firstName; }
	public String getLastName() { return lastName; }
	public void setLastName(String lastName) { this.lastName = lastName; }
	public String getCompanyName() { return companyName; }
	public void setCompanyName(String companyName) { this.companyName = companyName; }
	public String getRegistrationNumber() { return registrationNumber; }
	public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }
	public String getCompanySector() { return companySector; }
	public void setCompanySector(String companySector) { this.companySector = companySector; }
	public String getAddress() { return address; }
	public void setAddress(String address) { this.address = address; }
	public VerificationStatus getVerificationStatus() { return verificationStatus; }
	public void setVerificationStatus(VerificationStatus verificationStatus) { this.verificationStatus = verificationStatus; }
	public List<JobOffer> getOffers() { return offers; }
}
