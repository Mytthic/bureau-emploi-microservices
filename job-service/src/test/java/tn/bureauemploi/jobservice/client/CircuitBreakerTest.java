package tn.bureauemploi.jobservice.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.sun.net.httpserver.HttpServer;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import tn.bureauemploi.jobservice.exception.ApiException;
import tn.bureauemploi.jobservice.service.SkillMatchService;

/** The real Feign client and its circuit breaker, against a small HTTP server that plays the role of MS1. */
@SpringBootTest(properties = {
		// the same rules as config-repo/application.yml
		"resilience4j.circuitbreaker.instances.candidate-service.sliding-window-size=10",
		"resilience4j.circuitbreaker.instances.candidate-service.minimum-number-of-calls=5",
		"resilience4j.circuitbreaker.instances.candidate-service.failure-rate-threshold=50",
		"resilience4j.circuitbreaker.instances.candidate-service.permitted-number-of-calls-in-half-open-state=2",
		"resilience4j.circuitbreaker.instances.candidate-service.ignore-exceptions=feign.FeignException$FeignClientException" })
class CircuitBreakerTest {

	private static final AtomicInteger received = new AtomicInteger();
	private static HttpServer ms1;
	private static volatile int answer;

	@Autowired SkillMatchService matches;
	@Autowired CircuitBreakerRegistry circuits;

	@DynamicPropertySource
	static void fakeMs1(DynamicPropertyRegistry registry) throws IOException {
		ms1 = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		ms1.createContext("/", exchange -> {
			received.incrementAndGet();
			byte[] body = "[]".getBytes();
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(answer, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		ms1.start();
		registry.add("spring.cloud.openfeign.client.config.candidate-service.url",
				() -> "http://localhost:" + ms1.getAddress().getPort());
	}

	@AfterAll
	static void stop() {
		ms1.stop(0);
	}

	@BeforeEach
	void closedCircuit() {
		circuit().reset();
		received.set(0);
	}

	private CircuitBreaker circuit() {
		return circuits.circuitBreaker("candidate-service");
	}

	@Test
	void fiveFailuresOpenTheCircuitThenCandidateServiceIsNotCalledAnymore() {
		answer = 500;
		for (int i = 0; i < 8; i++) {
			assertThatThrownBy(() -> matches.matches())
					.isInstanceOf(ApiException.class).hasMessageContaining("try again later");
		}
		assertThat(circuit().getState()).isEqualTo(CircuitBreaker.State.OPEN);
		assertThat(received).hasValue(5);
	}

	@Test
	void theCircuitClosesAgainWhenCandidateServiceIsBack() {
		answer = 200;
		circuit().transitionToOpenState();
		circuit().transitionToHalfOpenState();
		matches.matches();
		matches.matches();
		assertThat(circuit().getState()).isEqualTo(CircuitBreaker.State.CLOSED);
	}

	@Test
	void aCandidateWithoutDossierIsNotAFailure() {
		answer = 404;
		for (int i = 0; i < 10; i++) {
			assertThat(matches.matches()).isEmpty();
		}
		assertThat(circuit().getState()).isEqualTo(CircuitBreaker.State.CLOSED);
		assertThat(received).hasValue(10);
	}
}
