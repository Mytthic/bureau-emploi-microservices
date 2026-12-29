package tn.bureauemploi.jobservice.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "required_skills")
public class RequiredSkill {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;
	@Column(nullable = false)
	private String skillCode;
	@Column(nullable = false)
	private String skillName;
	private Integer requiredLevel;
	@Column(nullable = false)
	private boolean mandatory;
	@ManyToOne(optional = false)
	@JoinColumn(name = "job_offer_id")
	private JobOffer jobOffer;

	public UUID getId() { return id; }
	public void setId(UUID id) { this.id = id; }
	public String getSkillCode() { return skillCode; }
	public void setSkillCode(String skillCode) { this.skillCode = skillCode; }
	public String getSkillName() { return skillName; }
	public void setSkillName(String skillName) { this.skillName = skillName; }
	public Integer getRequiredLevel() { return requiredLevel; }
	public void setRequiredLevel(Integer requiredLevel) { this.requiredLevel = requiredLevel; }
	public boolean isMandatory() { return mandatory; }
	public void setMandatory(boolean mandatory) { this.mandatory = mandatory; }
	public JobOffer getJobOffer() { return jobOffer; }
	public void setJobOffer(JobOffer jobOffer) { this.jobOffer = jobOffer; }
}
