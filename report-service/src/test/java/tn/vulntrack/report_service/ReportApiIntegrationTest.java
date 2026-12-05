package tn.vulntrack.report_service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import tn.vulntrack.report_service.client.VulnerabilityGateway;
import tn.vulntrack.report_service.client.VulnerabilitySummary;
import tn.vulntrack.report_service.exception.VulnerabilityServiceUnavailableException;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:reportapitest",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ReportApiIntegrationTest {

    private static final String ASSET = "880c7a9c-279b-434d-bcdf-3dee608afa8b";

    @TestConfiguration
    static class StubConfig {
        @Bean
        @Primary
        VulnerabilityGateway vulnerabilityGatewayStub() {
            return Mockito.mock(VulnerabilityGateway.class);
        }
    }

    @Value("${local.server.port}")
    int port;

    @Autowired
    VulnerabilityGateway gateway;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void resetStub() {
        reset(gateway);
    }

    private HttpResponse<String> post(String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/reports"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).GET().build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void createThenGetReturnsTheSameReport() throws Exception {
        when(gateway.findByAssetId(ASSET)).thenReturn(List.of(
                new VulnerabilitySummary("CRITICAL", "OPEN", "CREATED"),
                new VulnerabilitySummary("MEDIUM", "OPEN", "NONE")));

        HttpResponse<String> created = post("{\"assetId\":\"" + ASSET + "\"}");

        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(created.headers().firstValue("Location")).isPresent();
        assertThat(created.body()).contains("\"CRITICAL\":1").contains("\"openTickets\":1");

        String location = created.headers().firstValue("Location").orElseThrow();
        HttpResponse<String> fetched = get(URI.create(location).getPath());
        assertThat(fetched.statusCode()).isEqualTo(200);
        assertThat(fetched.body()).contains(ASSET);
    }

    @Test
    void listFilteredByAssetContainsTheReport() throws Exception {
        when(gateway.findByAssetId(ASSET)).thenReturn(List.of());
        post("{\"assetId\":\"" + ASSET + "\"}");

        HttpResponse<String> list = get("/api/v1/reports?assetId=" + ASSET);

        assertThat(list.statusCode()).isEqualTo(200);
        assertThat(list.body()).contains(ASSET);
    }

    @Test
    void invalidAssetIdIsRejectedWith400() throws Exception {
        HttpResponse<String> response = post("{\"assetId\":\"abc\"}");

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("UUID");
    }

    @Test
    void emptyBodyIsRejectedWith400() throws Exception {
        assertThat(post("{}").statusCode()).isEqualTo(400);
    }

    @Test
    void unknownReportIsNotFound() throws Exception {
        HttpResponse<String> response = get("/api/v1/reports/unknown-id");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body()).contains("Report not found");
    }

    @Test
    void unavailableVulnerabilityServiceGives503WithoutInternalDetails() throws Exception {
        when(gateway.findByAssetId(anyString())).thenThrow(new VulnerabilityServiceUnavailableException());

        HttpResponse<String> response = post("{\"assetId\":\"" + ASSET + "\"}");

        assertThat(response.statusCode()).isEqualTo(503);
        assertThat(response.body()).doesNotContain("vulnerability-service").doesNotContain("8082");
    }
}