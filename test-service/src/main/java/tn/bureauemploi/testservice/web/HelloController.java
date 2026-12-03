package tn.bureauemploi.testservice.web;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET /api/test/hello
 * Called through the gateway: http://localhost:8080/api/test/hello
 * Returns who is logged in (read from the Keycloak token) and their roles.
 */
@RestController
@RequestMapping("/api/test")
public class HelloController {

	// The port comes from config-repo/test-service.yml (via the Config Server)
	@Value("${server.port}")
	private String port;

	@GetMapping("/hello")
	public Map<String, Object> hello(Authentication authentication) {
		// Spring fills "authentication" from the validated JWT token
		List<String> roles = authentication.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority)
				.filter(r -> !r.equals("ROLE_offline_access") && !r.equals("ROLE_uma_authorization")
						&& !r.startsWith("ROLE_default-roles"))
				.toList();

		return Map.of(
				"message", "Hello " + authentication.getName() + ", the whole chain works!",
				"username", authentication.getName(),
				"roles", roles,
				"servedBy", "test-service on port " + port
		);
	}
}
