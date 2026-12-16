package in.agriconnect;

import java.util.HashMap;
import java.util.Map;
import java.net.http.*;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

abstract class ApiFixture extends IsolatedDatabase {
    @LocalServerPort int port;
    @Autowired JdbcTemplate db;
    static final String A = "buyer-a", B = "buyer-b", FARM = "grower-a", OTHER = "grower-b";
    static final String CART = "/me/cart", WISH = "/me/wishlist", ORDERS = "/me/orders";
    static final String SELL = "/me/products", RECEIVED = "/me/received-orders";
    final JsonMapper json = new JsonMapper();
    private static final String PASSWORD = UUID.randomUUID().toString();
    private static final Map<String,SessionClient> sessions = new HashMap<>();
    private static int activePort;
    @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder;

    // Only the generated test schema gets interactive fixtures. Release demo accounts have no password.
    @org.junit.jupiter.api.BeforeEach
    void prepare() {
        if (activePort == port) return;
        assertEquals(SCHEMA,db.queryForObject("select current_schema()",String.class));
        db.update("update users set demo=false,password_hash=? where demo",encoder.encode(PASSWORD));
        activePort = port;
        sessions.clear();
    }

    private SessionClient client(String alias) throws Exception {
        if (alias == null || !alias.matches("buyer-[ab]|grower-[a-f]")) {
            var anonymous = new SessionClient(port);
            anonymous.demoHeader = alias;
            return anonymous;
        }
        synchronized (sessions) {
            if (!sessions.containsKey(alias)) {
                var browser = new SessionClient(port);
                browser.signIn(alias + "@demo.invalid",PASSWORD);
                sessions.put(alias,browser);
            }
            return sessions.get(alias);
        }
    }

    HttpResponse<String> request(String actor, String method, String path, String body) throws Exception {
        return client(actor).raw(method,path,body,true);
    }

    JsonNode call(String actor, String method, String path, String body, int code) throws Exception {
        var result = request(actor, method, path, body);
        assertEquals(code, result.statusCode(), method + " " + path + " " + result.body());
        return result.body().isBlank() || !result.body().startsWith("{") && !result.body().startsWith("[")
                ? null : json.readTree(result.body());
    }

    JsonNode get(String actor, String path) throws Exception { return call(actor, "GET", path, null, 200); }

    String listing(String name, String price, String stock) {
        String initial = stock == null ? "" : ",\"initialStock\":{\"availableQty\":" + stock + ",\"lowStockThreshold\":2}";
        return """
            {"name":"%s","category":"vegetables","price":%s,"description":"Test crop","unit":"KG",
             "harvestDate":"2025-01-01","images":[{"storageKey":"demo/image.png","altText":"Crop"}]%s}
            """.formatted(name, price, initial);
    }

    long create(String seller, String name, String price, String stock) throws Exception {
        return call(seller, "POST", SELL, listing(name, price, stock), 201).get("id").asLong();
    }

    JsonNode add(String buyer, long id, String qty) throws Exception {
        return call(buyer, "POST", CART + "/" + id, "{\"quantity\":" + qty + "}", 200);
    }

    String checkout(String buyer) throws Exception {
        return "{\"addressId\":" + get(buyer, "/me/addresses").get(0).get("id").asLong()
                + ",\"idempotencyKey\":\"" + UUID.randomUUID() + "\"}";
    }

    void stock(long id, int qty) throws Exception {
        call(FARM, "PUT", SELL + "/" + id + "/stock",
                "{\"availableQty\":" + qty + ",\"lowStockThreshold\":2}", 200);
    }

    JsonNode product(long id) throws Exception { return get(null, "/products/" + id); }

    void amount(String expected, JsonNode actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual.decimalValue()), "Actual " + actual);
    }

    JsonNode status(String seller, String id, String status, int code) throws Exception {
        return call(seller, "PUT", RECEIVED + "/" + id + "/status", "{\"status\":\"" + status + "\"}", code);
    }
}
