package tn.bureauemploi.applicationservice.config;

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
 * OpenAPI description of MS3 (MS3 document: "contrat OpenAPI").
 * Swagger UI: http://localhost:8083/swagger-ui.html
 * Click "Authorize" and paste a Keycloak access token (without "Bearer ") to try the endpoints.
 */
@Configuration
public class OpenApiConfig {

	private static final String BEARER = "keycloak-bearer";

	@Bean
	public OpenAPI applicationServiceOpenApi() {
		return new OpenAPI()
				// "/" = the address of the page: the gateway (8080) or this service
				.servers(List.of(new Server().url("/")))
				.info(new Info()
						.title("MS3 - Application Service")
						.version("1.0")
						.description("Job applications, status history, interviews and evaluations. "
								+ "Roles: CANDIDAT, RECRUTEUR, ADMIN (Keycloak realm bureau-emploi)."))
				.components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
						.type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
				.addSecurityItem(new SecurityRequirement().addList(BEARER));
	}
}
