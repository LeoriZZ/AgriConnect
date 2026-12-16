package in.agriconnect;

import java.net.URI;
import java.net.http.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("prod")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.config.import=optional:file:../.env[.properties]",
        "spring.datasource.url=jdbc:postgresql://127.0.0.1:${POSTGRES_PORT:5433}/${POSTGRES_DB}",
        "server.address=127.0.0.1"})
class ProductionIT extends IsolatedDatabase {
    @LocalServerPort int port;

    @Test void secureCookieAndPrivateDocs() throws Exception {
        var client = new SessionClient(port);
        client.token();
        assertTrue(client.lastCookie.contains("; Secure"));
        assertTrue(client.lastCookie.contains("HttpOnly"));
        assertTrue(client.lastCookie.contains("SameSite=Lax"));
        client.demoHeader = "buyer-a";
        client.call("GET","/me/orders",null,401);
        for (String path : new String[]{"/swagger-ui/index.html","/v3/api-docs"}) {
            assertEquals(401,client.raw("GET",path,null,false).statusCode());
        }
    }

    @Test void rejectsDevelopmentOrigin() throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/auth/csrf"))
                .header("Origin","http://127.0.0.1:5173").GET().build();
        assertEquals(403,HttpClient.newHttpClient().send(request,HttpResponse.BodyHandlers.discarding()).statusCode());
    }
}
