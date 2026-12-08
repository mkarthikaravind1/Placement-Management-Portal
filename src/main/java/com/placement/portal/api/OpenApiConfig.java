package com.placement.portal.api;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// OpenAPI description for Swagger UI (/swagger-ui.html, JSON at /v3/api-docs).
// "Authorize" in Swagger UI takes the same email + password as the web login of that role.
@Configuration
public class OpenApiConfig {

    public static final String BASIC_AUTH = "basicAuth";

    @Bean
    public OpenAPI portalOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Placement Management Portal API")
                        .version("v1")
                        .description("""
                                JSON API of the college placement portal.
                                - /api/jobs is public.
                                - /api/student/**, /api/recruiter/** and /api/admin/** use HTTP Basic with the \
                                email and password of a student, recruiter or admin account.
                                Calls are stateless (no session cookie), so no CSRF token is needed."""))
                .components(new Components().addSecuritySchemes(BASIC_AUTH,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic")));
    }

    // Only the JSON API is documented, not the HTML page controllers
    @Bean
    public GroupedOpenApi portalApiGroup() {
        return GroupedOpenApi.builder().group("portal-api").pathsToMatch("/api/**").build();
    }
}
