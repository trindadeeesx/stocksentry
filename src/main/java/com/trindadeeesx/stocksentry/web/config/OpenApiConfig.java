package com.trindadeeesx.stocksentry.web.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Metadados do contrato OpenAPI. O JSON gerado em /v3/api-docs é exportado no CI
 * e publicado como documentação estática no GitHub Pages.
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    private static final String DESCRIPTION = """
            Multi-tenant inventory control with critical-stock alerts by e-mail, Web Push \
            and Server-Sent Events.

            ## Authentication

            Sign up a company with `POST /api/v1/auth/register` or log in with \
            `POST /api/v1/auth/login`, then send the returned token as \
            `Authorization: Bearer <token>`. Every request is scoped to the caller's company.

            ## Errors

            Errors return a JSON body `{"error": "<message>"}` (the SSE stream returns only \
            the status).

            | Status | When |
            |---|---|
            | 400 | Invalid body, parameter or value, or not enough stock for an exit |
            | 401 | Missing or invalid token, or an invalid SSE ticket |
            | 403 | The user's role is not allowed (for example, an OPERATOR managing users) |
            | 404 | The resource does not exist in the caller's company |
            | 409 | Uniqueness conflict, such as an e-mail or SKU already in use |
            | 422 | Business rule violated, such as a report with no e-mail destination |
            | 429 | Rate limit reached |
            | 502 | The e-mail or push provider failed |
            """;

    @Bean
    public OpenAPI stocksentryOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("StockSentry API")
                        .version("v1")
                        .description(DESCRIPTION)
                        .license(new License().name("MIT")))
                .tags(List.of(
                        new Tag().name("Auth"),
                        new Tag().name("Users"),
                        new Tag().name("Products"),
                        new Tag().name("Stock movements"),
                        new Tag().name("Alerts"),
                        new Tag().name("Real-time events"),
                        new Tag().name("Web Push")))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
