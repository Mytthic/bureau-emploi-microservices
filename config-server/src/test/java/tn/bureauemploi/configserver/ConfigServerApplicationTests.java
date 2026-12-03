package tn.bureauemploi.configserver;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Checks that the application starts (Eureka registration is turned off for the test)
@SpringBootTest(properties = "eureka.client.enabled=false")
class ConfigServerApplicationTests {

	@Test
	void contextLoads() {
	}
}
