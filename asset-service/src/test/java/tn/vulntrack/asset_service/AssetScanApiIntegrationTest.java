package tn.vulntrack.asset_service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import tn.vulntrack.asset_service.client.ScanClient;
import tn.vulntrack.asset_service.client.StartedScan;
import tn.vulntrack.asset_service.client.VulnerabilityClient;
import tn.vulntrack.asset_service.exception.ImportUnavailableException;
import tn.vulntrack.asset_service.exception.ScanUnavailableException;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:assetscantest",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class AssetScanApiIntegrationTest {

    private static final Pattern ID = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"");

    @Value("${local.server.port}")
    int port;

    @MockitoBean
    ScanClient scanClient;

    @MockitoBean
    VulnerabilityClient vulnerabilityClient;

    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json");

        HttpRequest request = body == null
                ? builder.method(method, BodyPublishers.noBody()).build()
                : builder.method(method, BodyPublishers.ofString(body)).build();

        return client.send(request, BodyHandlers.ofString());
    }

    private String createAsset() throws Exception {
        String body = "{\"name\":\"srv-" + UUID.randomUUID()
                + "\",\"type\":\"SERVER\",\"address\":\"10.0.0.12\"}";

        HttpResponse<String> response = send("POST", "/api/v1/assets", body);
        assertThat(response.statusCode()).isEqualTo(201);

        Matcher matcher = ID.matcher(response.body());
        assertThat(matcher.find()).isTrue();

        return matcher.group(1);
    }

    @Test
    void startScan_returns202WithTheScanId() throws Exception {
        String assetId = createAsset();

        when(scanClient.startScan(eq(assetId), any(), eq("SERVER")))
                .thenReturn(new StartedScan("SCAN-123", "RUNNING"));

        HttpResponse<String> response = send(
                "POST", "/api/v1/assets/" + assetId + "/scans", null);

        assertThat(response.statusCode()).isEqualTo(202);
        assertThat(response.body()).contains("\"scanId\":\"SCAN-123\"", "RUNNING");
        verify(vulnerabilityClient).requestImport(eq("SCAN-123"), eq(assetId), any());
    }

    @Test
    void startScan_unknownAsset_returns404() throws Exception {
        HttpResponse<String> response = send(
                "POST", "/api/v1/assets/unknown/scans", null);

        assertThat(response.statusCode()).isEqualTo(404);
        verifyNoInteractions(scanClient);
    }

    @Test
    void startScan_scanServiceDown_returns503() throws Exception {
        String assetId = createAsset();

        when(scanClient.startScan(any(), any(), any()))
                .thenThrow(new ScanUnavailableException("down", null));

        HttpResponse<String> response = send(
                "POST", "/api/v1/assets/" + assetId + "/scans", null);

        assertThat(response.statusCode()).isEqualTo(503);
        assertThat(response.body()).contains("scan-service is currently unavailable");
        verify(vulnerabilityClient, never()).requestImport(any(), any(), any());
    }

    @Test
    void startScan_vulnerabilityServiceDown_returns503WithTheScanId() throws Exception {
        String assetId = createAsset();

        when(scanClient.startScan(any(), any(), any()))
                .thenReturn(new StartedScan("SCAN-123", "RUNNING"));

        doThrow(new ImportUnavailableException("SCAN-123", null))
                .when(vulnerabilityClient).requestImport(eq("SCAN-123"), eq(assetId), any());

        HttpResponse<String> response = send(
                "POST", "/api/v1/assets/" + assetId + "/scans", null);

        assertThat(response.statusCode()).isEqualTo(503);
        assertThat(response.body()).contains("SCAN-123", "POST /api/v1/scan-imports");
    }
}