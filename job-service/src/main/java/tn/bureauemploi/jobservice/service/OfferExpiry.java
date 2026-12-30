package tn.bureauemploi.jobservice.service;

import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** At the start and then every hour: the offers whose deadline has passed become "Expired". */
@Configuration
@EnableScheduling
public class OfferExpiry {

	private static final Logger log = LoggerFactory.getLogger(OfferExpiry.class);

	private final JobService jobService;

	public OfferExpiry(JobService jobService) {
		this.jobService = jobService;
	}

	@Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
	public void expireOffers() {
		int expired = jobService.expireOffers();
		if (expired > 0) {
			log.info("{} job offer(s) expired", expired);
		}
	}
}
