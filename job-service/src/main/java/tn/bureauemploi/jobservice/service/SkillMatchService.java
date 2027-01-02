package tn.bureauemploi.jobservice.service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import tn.bureauemploi.jobservice.client.CandidateClient;
import tn.bureauemploi.jobservice.dto.JobMatchResponse;
import tn.bureauemploi.jobservice.entity.JobOffer;
import tn.bureauemploi.jobservice.entity.RequiredSkill;
import tn.bureauemploi.jobservice.exception.ApiException;

/** "You match 3 of 4 skills": the offers come from here, the skills of the candidate from candidate-service. */
@Service
public class SkillMatchService {

	private final JobService jobService;
	private final CandidateClient candidates;

	public SkillMatchService(JobService jobService, CandidateClient candidates) {
		this.jobService = jobService;
		this.candidates = candidates;
	}

	/** Empty if the candidate has no dossier yet: there is nothing to compare. */
	public List<JobMatchResponse> matches() {
		Set<String> mine;
		try {
			mine = candidates.mySkills().stream()
					.map(owned -> normalize(owned.skill().name()))
					.collect(Collectors.toSet());
		} catch (FeignException.NotFound e) {
			return List.of();
		} catch (FeignException | CallNotPermittedException e) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Your skills are not available, try again later");
		}
		return jobService.search(null, null, null).stream()
				.filter(offer -> !offer.getRequiredSkills().isEmpty())
				.map(offer -> compare(offer, mine))
				.toList();
	}

	private static JobMatchResponse compare(JobOffer offer, Set<String> mine) {
		Map<Boolean, List<String>> skills = offer.getRequiredSkills().stream()
				.map(RequiredSkill::getSkillName)
				.collect(Collectors.partitioningBy(name -> mine.contains(normalize(name))));
		return new JobMatchResponse(offer.getId(), skills.get(true), skills.get(false));
	}

	private static String normalize(String skill) {
		return skill.trim().toLowerCase(Locale.ROOT);
	}
}
