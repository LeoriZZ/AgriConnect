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
        "PROD_ORIGINS=https://market.test.invalid","MAIL_FROM=accounts@test.invalid","SMTP_HOST=mail.test.invalid",
        "SMTP_USER=fixture","SMTP_PASSWORD=${random.uuid}","server.address=127.0.0.1"})
class ProductionIT extends IsolatedDatabase {
    @LocalServerPort int port;

    @Test void productionGuardsExistingAccounts(
            @org.springframework.beans.factory.annotation.Autowired in.agriconnect.market.AccountStore accounts,
            @org.springframework.beans.factory.annotation.Autowired org.springframework.security.crypto.password.PasswordEncoder encoder,
            @org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate db) throws Exception {
        var client=new SessionClient(port);
        client.token();
        var secret=java.util.UUID.randomUUID().toString();
        var email=java.util.UUID.randomUUID()+"@example.invalid";
        long id=accounts.provisionAdmin(email,encoder.encode(secret));
        var login=client.json.writeValueAsString(java.util.Map.of("email",email,"password",secret));
        var duplicate=client.json.writeValueAsString(java.util.Map.of("fullName","Fixture","email",email,
                "password",secret,"confirmation",secret,"role","CUSTOMER"));
        assertNull(client.call("POST","/auth/register",duplicate,202));
        client.call("POST","/auth/login",login,401);
        db.update("update users set email_verified_at=now() where id=?",id);
        client.call("POST","/auth/login",login,401);
        client.call("GET","/admin/operations",null,401);
        db.update("update users set role='CUSTOMER',email_verified_at=null where id=?",id);
        client.call("POST","/auth/login",login,401);
        db.update("update users set email_verified_at=now() where id=?",id);
        client.call("POST","/auth/login",login,200);
    }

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
