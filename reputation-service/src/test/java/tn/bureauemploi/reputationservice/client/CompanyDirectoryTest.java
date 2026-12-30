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

/** The real Feign client, against a small HTTP server that plays the role of MS2. */
@SpringBootTest
class CompanyDirectoryTest {

	private static final UUID TECH_SOLUTIONS = UUID.randomUUID();
	private static HttpServer ms2;
	private static volatile int answer;
	private static volatile String receivedPath;
	private static volatile String receivedToken;

	@Autowired CompanyDirectory companies;

	@DynamicPropertySource
	static void fakeMs2(DynamicPropertyRegistry registry) throws IOException {
		ms2 = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		ms2.createContext("/", exchange -> {
			receivedPath = exchange.getRequestURI().getPath();
			receivedToken = exchange.getRequestHeaders().getFirst("Authorization");
			byte[] body = ("[{\"recruiterId\":\"" + TECH_SOLUTIONS
					+ "\",\"companyName\":\"TechSolutions\",\"companySector\":\"IT\"}]").getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(answer, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		ms2.start();
		registry.add("spring.cloud.openfeign.client.config.job-service.url",
				() -> "http://localhost:" + ms2.getAddress().getPort());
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
		ms2.stop(0);
	}

	@Test
	void findsACompanyAndForwardsTheToken() {
		assertThatCode(() -> companies.requireCompany(TECH_SOLUTIONS)).doesNotThrowAnyException();
		assertThat(receivedPath).isEqualTo("/api/recruiters/companies");
		assertThat(receivedToken).isEqualTo("Bearer token-of-ahmed");
	}

	@Test
	void givesTheNameButNeverFailsForIt() {
		assertThat(companies.nameOf(TECH_SOLUTIONS)).isPresent();
		assertThat(companies.nameOf(UUID.randomUUID())).isEmpty();
		answer = 503;
		assertThat(companies.nameOf(TECH_SOLUTIONS)).isEmpty();
	}

	@Test
	void refusesAnUnknownCompany() {
		assertThatThrownBy(() -> companies.requireCompany(UUID.randomUUID())).isInstanceOf(NotFoundException.class);
	}

	@Test
	void saysThatMs2IsNotAvailable() {
		answer = 503;
		assertThatThrownBy(() -> companies.requireCompany(TECH_SOLUTIONS))
			.isInstanceOf(ServiceUnavailableException.class);
	}
}
