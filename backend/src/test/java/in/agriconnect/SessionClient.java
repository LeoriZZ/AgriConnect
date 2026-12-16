package in.agriconnect;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

class SessionClient {
    final HttpClient client = HttpClient.newHttpClient();
    final JsonMapper json = new JsonMapper();
    final String base;
    String cookie;
    String csrf;
    String lastCookie;
    String demoHeader;

    SessionClient(int port) { base = "http://127.0.0.1:" + port; }

    HttpResponse<String> raw(String method, String path, String body, boolean withCsrf) throws Exception {
        boolean docs = path.startsWith("/v3/") || path.startsWith("/swagger-ui/");
        var builder = HttpRequest.newBuilder(URI.create(base + (docs ? "" : "/api/v1") + path))
                .timeout(Duration.ofSeconds(30));
        if (demoHeader != null) builder.header("X-Demo-Actor",demoHeader);
        if (cookie != null) builder.header("Cookie",cookie);
        if (withCsrf && csrf != null) builder.header("X-CSRF-TOKEN",csrf);
        if (body != null) builder.header("Content-Type","application/json");
        var payload = body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body);
        var response = client.send(builder.method(method,payload).build(),HttpResponse.BodyHandlers.ofString());
        response.headers().firstValue("Set-Cookie").ifPresent(header -> {
            lastCookie = header;
            cookie = header.split(";")[0];
        });
        return response;
    }

    void token() throws Exception {
        var result = raw("GET","/auth/csrf",null,false);
        assertEquals(200,result.statusCode());
        csrf = json.readTree(result.body()).get("token").asText();
    }

    JsonNode call(String method, String path, String body, int status) throws Exception {
        var result = raw(method,path,body,true);
        assertEquals(status,result.statusCode(),method + " " + path);
        return result.body().isBlank() ? null : json.readTree(result.body());
    }

    JsonNode signIn(String email, String password) throws Exception {
        token();
        var user = call("POST","/auth/login",json.writeValueAsString(java.util.Map.of("email",email,"password",password)),200);
        token();
        return user;
    }
}
