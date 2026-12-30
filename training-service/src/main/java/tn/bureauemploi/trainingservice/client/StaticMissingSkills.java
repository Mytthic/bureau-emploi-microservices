package tn.bureauemploi.trainingservice.client;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** To work on this service alone, without MS1 and MS2: nothing to recommend. */
@Component
@ConditionalOnProperty(name = "training.candidate-check.mode", havingValue = "static", matchIfMissing = true)
public class StaticMissingSkills implements MissingSkills {

	@Override
	public List<List<String>> ofTheCandidate() {
		return List.of();
	}
}
