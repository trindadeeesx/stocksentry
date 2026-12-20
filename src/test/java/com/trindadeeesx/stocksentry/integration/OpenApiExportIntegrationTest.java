package com.trindadeeesx.stocksentry.integration;

import com.trindadeeesx.stocksentry.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Gera o contrato OpenAPI a partir da aplicação rodando e grava em
 * target/openapi/openapi.json. O workflow de docs publica esse arquivo no GitHub Pages.
 */
@IntegrationTest
class OpenApiExportIntegrationTest {

    @Autowired Environment environment;

    @Test
    void exportsTheOpenApiContract() throws Exception {
        String port = environment.getRequiredProperty("local.server.port");
        HttpResponse<String> response = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/v3/api-docs")).build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"/api/v1/products\"", "bearerAuth");
        // Cada grupo aparece uma vez só na lista de tags, já com a descrição.
        assertThat(response.body().split("\"name\":\"Stock movements\"", -1)).hasSize(2);

        Path out = Path.of("target", "openapi", "openapi.json");
        Files.createDirectories(out.getParent());
        Files.writeString(out, response.body());
    }
}
