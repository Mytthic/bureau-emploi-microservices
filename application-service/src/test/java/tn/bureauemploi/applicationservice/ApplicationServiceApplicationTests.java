package tn.bureauemploi.applicationservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Checks that the application starts. Test settings: src/test/resources/application.yml
// (no Config Server, no Eureka, H2 in-memory database instead of PostgreSQL)
@SpringBootTest
class ApplicationServiceApplicationTests {

	@Test
	void contextLoads() {
	}
}
