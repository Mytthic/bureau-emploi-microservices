package tn.bureauemploi.trainingservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * API documentation generated from the controllers.
 *   Swagger UI: http://localhost:8084/swagger-ui.html   (button "Authorize": paste a Keycloak token)
 *   JSON:       http://localhost:8084/v3/api-docs
 */
@Configuration
public class OpenApiConfig {

	@Bean
	public OpenAPI trainingOpenApi() {
		return new OpenAPI()
				.info(new Info()
						.title("MS4 - Training Service")
						.version("1.0")
						.description("Trainers, trainings, sessions, enrollments and certificates."))
				.components(new Components().addSecuritySchemes("keycloak",
						new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
				.addSecurityItem(new SecurityRequirement().addList("keycloak"));
	}
}
