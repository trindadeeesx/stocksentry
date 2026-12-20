package com.trindadeeesx.stocksentry.web.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Metadados do contrato OpenAPI. O JSON gerado em /v3/api-docs é exportado no CI
 * e publicado como documentação estática no GitHub Pages.
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    /** Ordem dos grupos na documentação: do cadastro ao tempo real. */
    private static final List<String> TAG_ORDER = List.of(
            "Auth", "Users", "Products", "Stock movements", "Alerts", "Real-time events", "Web Push");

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
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
    /** Junta as tags repetidas (uma por endpoint) e ordena os grupos pelo fluxo de uso. */
    @Bean
    public OpenApiCustomizer orderedTags() {
        return openApi -> {
            if (openApi.getTags() == null) {
                return;
            }
            Map<String, Tag> byName = new LinkedHashMap<>();
            for (Tag tag : openApi.getTags()) {
                byName.merge(tag.getName(), tag, (kept, other) -> kept.getDescription() != null ? kept : other);
            }
            openApi.setTags(byName.values().stream()
                    .sorted(Comparator.comparingInt(tag -> {
                        int index = TAG_ORDER.indexOf(tag.getName());
                        return index < 0 ? TAG_ORDER.size() : index;
                    }))
                    .toList());
        };
    }
}
