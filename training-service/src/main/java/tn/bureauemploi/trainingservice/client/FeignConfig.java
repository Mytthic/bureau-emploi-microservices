package tn.bureauemploi.trainingservice.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import feign.RequestInterceptor;

/** Turns on OpenFeign and forwards the user's token, otherwise MS1 answers 401. */
@Configuration
@EnableFeignClients(clients = { CandidateClient.class, JobClient.class })
@ConditionalOnProperty(name = "training.candidate-check.mode", havingValue = "remote")
public class FeignConfig {

	@Bean
	public RequestInterceptor bearerTokenRelay() {
		return template -> {
			if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
				String authorization = attributes.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
				if (authorization != null) {
					template.header(HttpHeaders.AUTHORIZATION, authorization);
				}
			}
		};
	}
}
