package in.agriconnect;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class FoundationIT {
    @LocalServerPort
    int port;

    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> get(String path, String origin) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/" + path))
                .header("Origin", origin).GET().build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void migratedDatabaseIsReadable() throws Exception {
        var response = get("health", "http://127.0.0.1:5173");
        assertEquals(200, response.statusCode());
        assertEquals("{\"status\":\"UP\"}", response.body());
        assertEquals("http://127.0.0.1:5173",
                response.headers().firstValue("Access-Control-Allow-Origin").orElseThrow());

        var categories = get("categories", "http://127.0.0.1:5173");
        assertEquals(200, categories.statusCode());
        assertTrue(categories.body().contains("\"slug\":\"vegetables\""));
        assertFalse(categories.body().contains("displayOrder"));
    }

    @Test
    void rejectsUnknownOriginsAndRoutes() throws Exception {
        assertEquals(403, get("health", "https://unlisted.invalid").statusCode());
        assertEquals(403, get("unmapped", "http://127.0.0.1:5173").statusCode());
    }
}
