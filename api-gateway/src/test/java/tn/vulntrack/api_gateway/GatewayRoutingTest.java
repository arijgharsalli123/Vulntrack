package tn.vulntrack.api_gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.sun.net.httpserver.HttpServer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayRoutingTest {

    // Two fake backends: each one answers with its own name, the method and the URI it received
    private static final HttpServer ASSET_STUB = startStub("asset-stub");
    private static final HttpServer VULN_STUB = startStub("vulnerability-stub");

    @DynamicPropertySource
    static void routeTargets(DynamicPropertyRegistry registry) {
        registry.add("ASSET_SERVICE_HOST", () -> "127.0.0.1");
        registry.add("ASSET_SERVICE_PORT", () -> ASSET_STUB.getAddress().getPort());
        registry.add("VULN_SERVICE_HOST", () -> "127.0.0.1");
        registry.add("VULN_SERVICE_PORT", () -> VULN_STUB.getAddress().getPort());
    }

    @AfterAll
    static void stopStubs() {
        ASSET_STUB.stop(0);
        VULN_STUB.stop(0);
    }

    @Value("${local.server.port}")
    int port;

    private final HttpClient client = HttpClient.newHttpClient();

    private static HttpServer startStub(String name) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                String body = name + ":" + exchange.getRequestMethod() + " " + exchange.getRequestURI();
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(bytes);
                }
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build();
        return client.send(request, BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString("{}"))
                .build();
        return client.send(request, BodyHandlers.ofString());
    }

    @Test
    void assetsRoute_forwardsToAssetService() throws Exception {
        HttpResponse<String> response = get("/api/v1/assets");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("asset-stub:GET /api/v1/assets");
    }

    @Test
    void assetScanRoute_forwardsTheNestedPath() throws Exception {
        HttpResponse<String> response = post("/api/v1/assets/abc/scans");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("asset-stub:POST /api/v1/assets/abc/scans");
    }

    @Test
    void vulnerabilitiesRoute_forwardsPathAndQuery() throws Exception {
        HttpResponse<String> response = get("/api/v1/vulnerabilities?severity=HIGH&assetId=a1");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .isEqualTo("vulnerability-stub:GET /api/v1/vulnerabilities?severity=HIGH&assetId=a1");
    }

    @Test
    void scanImportsRoute_forwardsToVulnerabilityService() throws Exception {
        HttpResponse<String> response = post("/api/v1/scan-imports");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("vulnerability-stub:POST /api/v1/scan-imports");
    }

    @Test
    void unknownPath_returns404() throws Exception {
        assertThat(get("/api/v1/unknown").statusCode()).isEqualTo(404);
        assertThat(get("/anything-else").statusCode()).isEqualTo(404);
    }

    @Test
    void actuatorEnv_isNotExposed() throws Exception {
        assertThat(get("/actuator/env").statusCode()).isEqualTo(404);
    }

    @Test
    void health_isUp() throws Exception {
        HttpResponse<String> response = get("/actuator/health");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("UP");
    }
}