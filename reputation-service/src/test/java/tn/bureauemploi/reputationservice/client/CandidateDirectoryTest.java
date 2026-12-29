package tn.bureauemploi.reputationservice.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.sun.net.httpserver.HttpServer;

import tn.bureauemploi.reputationservice.exception.NotFoundException;
import tn.bureauemploi.reputationservice.exception.ServiceUnavailableException;

/** The real Feign client, against a small HTTP server that plays the role of MS1. */
@SpringBootTest
class CandidateDirectoryTest {

	private static final UUID AHMED = UUID.randomUUID();
	private static HttpServer ms1;
	private static volatile int answer;
	private static volatile String receivedPath;
	private static volatile String receivedToken;

	@Autowired CandidateDirectory candidates;

	@DynamicPropertySource
	static void fakeMs1(DynamicPropertyRegistry registry) throws IOException {
		ms1 = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		ms1.createContext("/", exchange -> {
			receivedPath = exchange.getRequestURI().toString();
			receivedToken = exchange.getRequestHeaders().getFirst("Authorization");
			byte[] body = ("[{\"userId\":\"" + AHMED
					+ "\",\"fullName\":\"Ahmed Ben Ali\",\"city\":\"Tunis\"}]").getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(answer, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		ms1.start();
		registry.add("spring.cloud.openfeign.client.config.candidate-service.url",
				() -> "http://localhost:" + ms1.getAddress().getPort());
	}

	@BeforeEach
	void aUserIsCalling() {
		answer = 200;
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader("Authorization", "Bearer token-of-ahmed");
		RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
	}

	@AfterEach
	void clean() {
		RequestContextHolder.resetRequestAttributes();
	}

	@AfterAll
	static void stop() {
		ms1.stop(0);
	}

	@Test
	void findsACandidateAndForwardsTheToken() {
		assertThatCode(() -> candidates.requireCandidate(AHMED)).doesNotThrowAnyException();
		assertThat(receivedPath).isEqualTo("/api/candidates/names?ids=" + AHMED);
		assertThat(receivedToken).isEqualTo("Bearer token-of-ahmed");
	}

	@Test
	void refusesAnUnknownCandidate() {
		assertThatThrownBy(() -> candidates.requireCandidate(UUID.randomUUID())).isInstanceOf(NotFoundException.class);
	}

	@Test
	void saysThatMs1IsNotAvailable() {
		answer = 503;
		assertThatThrownBy(() -> candidates.requireCandidate(AHMED))
			.isInstanceOf(ServiceUnavailableException.class);
	}
}
