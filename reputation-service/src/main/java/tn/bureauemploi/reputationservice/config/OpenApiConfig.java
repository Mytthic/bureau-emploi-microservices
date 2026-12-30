package tn.bureauemploi.reputationservice.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

/**
 * OpenAPI contract (asked by the spec) generated from the controllers.
 *   JSON:       http://localhost:8085/v3/api-docs
 *   Swagger UI: http://localhost:8085/swagger-ui.html
 * Click "Authorize" and paste a Keycloak access token to try the endpoints.
 */
@Configuration
public class OpenApiConfig {

	@Bean
	public OpenAPI reputationOpenApi() {
		return new OpenAPI()
				// "/" = the address of the page: the gateway (8080) or this service
				.servers(List.of(new Server().url("/")))
				.info(new Info()
						.title("MS5 - Reputation & Mediation Service")
						.version("1.0")
						.description("Company reviews, candidate recommendations, follow-ups after hiring, "
								+ "complaint requests, official complaints and mediation actions."))
				.components(new Components().addSecuritySchemes("keycloak",
						new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
				.addSecurityItem(new SecurityRequirement().addList("keycloak"));
	}
}
