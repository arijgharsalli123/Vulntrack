package tn.vulntrack.asset_service;

import static org.assertj.core.api.Assertions.assertThat;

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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:assetapitest",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class AssetApiIntegrationTest {

    private static final Pattern ID = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"");

    @Value("${local.server.port}")
    int port;

    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json");

        HttpRequest request = body == null
                ? builder.method(method, BodyPublishers.noBody()).build()
                : builder.method(method, BodyPublishers.ofString(body)).build();

        return client.send(request, BodyHandlers.ofString());
    }

    private static String assetJson(String name, String type, String address) {
        return "{\"name\":\"" + name + "\",\"type\":\"" + type + "\",\"address\":\"" + address + "\"}";
    }

    private static String uniqueName() {
        return "srv-" + UUID.randomUUID();
    }

    private String createAndGetId(String name) throws Exception {
        HttpResponse<String> response = send("POST", "/api/v1/assets",
                assetJson(name, "SERVER", "10.0.0.12"));

        assertThat(response.statusCode()).isEqualTo(201);

        Matcher matcher = ID.matcher(response.body());
        assertThat(matcher.find()).isTrue();

        return matcher.group(1);
    }

    @Test
    void create_returns201WithLocationAndBody() throws Exception {
        String name = uniqueName();

        HttpResponse<String> response = send("POST", "/api/v1/assets",
                assetJson(name, "SERVER", "10.0.0.12"));

        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.headers().firstValue("Location").orElse(""))
                .startsWith("/api/v1/assets/");
        assertThat(response.body()).contains(
                "\"name\":\"" + name + "\"",
                "\"type\":\"SERVER\"",
                "createdAt");
    }

    @Test
    void get_existingAsset_returns200() throws Exception {
        String name = uniqueName();
        String id = createAndGetId(name);

        HttpResponse<String> response = send("GET", "/api/v1/assets/" + id, null);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains(name);
    }

    @Test
    void get_unknownAsset_returns404() throws Exception {
        HttpResponse<String> response = send("GET", "/api/v1/assets/unknown", null);

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body()).contains("Asset not found: unknown");
    }

    @Test
    void list_containsCreatedAsset() throws Exception {
        String name = uniqueName();
        createAndGetId(name);

        HttpResponse<String> response = send("GET", "/api/v1/assets", null);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains(name);
    }

    @Test
    void create_blankName_returns400() throws Exception {
        HttpResponse<String> response = send("POST", "/api/v1/assets",
                assetJson(" ", "SERVER", "10.0.0.12"));

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("name");
    }

    @Test
    void create_unknownType_returns400() throws Exception {
        HttpResponse<String> response = send("POST", "/api/v1/assets",
                assetJson(uniqueName(), "TOASTER", "10.0.0.12"));

        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void create_duplicateName_returns409() throws Exception {
        String name = uniqueName();
        createAndGetId(name);

        HttpResponse<String> response = send("POST", "/api/v1/assets",
                assetJson(name, "SERVER", "10.0.0.99"));

        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void update_changesFields() throws Exception {
        String id = createAndGetId(uniqueName());
        String newName = uniqueName();

        HttpResponse<String> response = send("PUT", "/api/v1/assets/" + id,
                assetJson(newName, "WEB_APP", "https://example.test"));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains(
                newName,
                "WEB_APP",
                "https://example.test");
    }

    @Test
    void update_unknownAsset_returns404() throws Exception {
        HttpResponse<String> response = send("PUT", "/api/v1/assets/unknown",
                assetJson(uniqueName(), "SERVER", "10.0.0.12"));

        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void update_toAnotherAssetsName_returns409() throws Exception {
        String takenName = uniqueName();
        createAndGetId(takenName);

        String id = createAndGetId(uniqueName());

        HttpResponse<String> response = send("PUT", "/api/v1/assets/" + id,
                assetJson(takenName, "SERVER", "10.0.0.12"));

        assertThat(response.statusCode()).isEqualTo(409);
    }

    @Test
    void delete_removesTheAsset() throws Exception {
        String id = createAndGetId(uniqueName());

        assertThat(send("DELETE", "/api/v1/assets/" + id, null).statusCode())
                .isEqualTo(204);

        assertThat(send("GET", "/api/v1/assets/" + id, null).statusCode())
                .isEqualTo(404);

        assertThat(send("DELETE", "/api/v1/assets/" + id, null).statusCode())
                .isEqualTo(404);
    }
}