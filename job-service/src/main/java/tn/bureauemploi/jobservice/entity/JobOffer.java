package tn.bureauemploi.jobservice.entity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "job_offers")
public class JobOffer {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;
	@Column(nullable = false)
	private String title;
	@Column(nullable = false, columnDefinition = "TEXT")
	private String description;
	@Column(nullable = false)
	private String location;
	@Column(nullable = false)
	private String contractType;
	private Double salaryMin;
	private Double salaryMax;
	private LocalDate deadline;
	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private JobOfferStatus status = JobOfferStatus.DRAFT;

	@ManyToOne(optional = false, fetch = FetchType.EAGER)
	@JoinColumn(name = "recruiter_id")
	private Recruiter recruiter;
	@ManyToOne(optional = false, fetch = FetchType.EAGER)
	@JoinColumn(name = "category_id")
	private JobCategory category;
	@OneToMany(mappedBy = "jobOffer", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
	private List<RequiredSkill> requiredSkills = new ArrayList<>();
	@OneToMany(mappedBy = "jobOffer", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
	private List<JobOfferHistory> histories = new ArrayList<>();

	/** Can candidates see it and apply today? Published, the deadline has not passed, and the company can recruit. */
	public boolean acceptsApplications() {
		return status == JobOfferStatus.PUBLISHED && !deadlinePassed() && recruiter.canRecruit();
	}

	public boolean deadlinePassed() {
		return deadline != null && deadline.isBefore(LocalDate.now());
	}

	/** The last time the offer got this status, if it ever had it. */
	public Optional<JobOfferHistory> lastChangeTo(JobOfferStatus wanted) {
		return histories.stream()
				.filter(history -> history.getNewStatus() == wanted)
				.max(Comparator.comparing(JobOfferHistory::getChangedAt));
	}

	public UUID getId() { return id; }
	public void setId(UUID id) { this.id = id; }
	public String getTitle() { return title; }
	public void setTitle(String title) { this.title = title; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public String getLocation() { return location; }
	public void setLocation(String location) { this.location = location; }
	public String getContractType() { return contractType; }
	public void setContractType(String contractType) { this.contractType = contractType; }
	public Double getSalaryMin() { return salaryMin; }
	public void setSalaryMin(Double salaryMin) { this.salaryMin = salaryMin; }
	public Double getSalaryMax() { return salaryMax; }
	public void setSalaryMax(Double salaryMax) { this.salaryMax = salaryMax; }
	public LocalDate getDeadline() { return deadline; }
	public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
	public JobOfferStatus getStatus() { return status; }
	public void setStatus(JobOfferStatus status) { this.status = status; }
	public Recruiter getRecruiter() { return recruiter; }
	public void setRecruiter(Recruiter recruiter) { this.recruiter = recruiter; }
	public JobCategory getCategory() { return category; }
	public void setCategory(JobCategory category) { this.category = category; }
	public List<RequiredSkill> getRequiredSkills() { return requiredSkills; }
	public void setRequiredSkills(List<RequiredSkill> requiredSkills) { this.requiredSkills = requiredSkills; }
	public List<JobOfferHistory> getHistories() { return histories; }
}
