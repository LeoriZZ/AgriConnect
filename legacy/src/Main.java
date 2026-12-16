import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static java.nio.charset.StandardCharsets.UTF_8;

public class Main {
    private static final Marketplace market = new Marketplace();
    private static final Path web = Path.of("web").toAbsolutePath();

    public static void main(String[] args) throws IOException {
        String hostedPort = System.getenv("PORT");
        int port = args.length > 0 ? Integer.parseInt(args[0])
                : hostedPort != null ? Integer.parseInt(hostedPort) : 8080;
        String host = hostedPort != null ? "0.0.0.0" : "127.0.0.1";
        HttpServer server = HttpServer.create(new InetSocketAddress(host, port), 0);
        server.createContext("/api/", Main::handleApi);
        server.createContext("/", Main::serveFile);
        // The default executor processes requests sequentially for this local demo.
        server.start();
        System.out.println("AgriConnect is running at http://127.0.0.1:" + port + "/");
        System.out.println("Press Ctrl+C to stop. Restarting resets all demo records.");
    }

    private static Map<String, String> readFields(String input) {
        Map<String, String> fields = new HashMap<>();
        if (input != null) {
            for (String pair : input.split("&")) {
                String[] parts = pair.split("=", 2);
                if (parts.length == 2) {
                    fields.put(URLDecoder.decode(parts[0], UTF_8), URLDecoder.decode(parts[1], UTF_8));
                }
            }
        }
        return fields;
    }

    private static int number(Map<String, String> fields, String key) {
        try {
            return Integer.parseInt(fields.get(key));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Enter a whole number for " + key + ".");
        }
    }

    private static String update(String path, Map<String, String> fields) {
        switch (path) {
            case "/api/save":
                market.saveProduct(number(fields, "id"), number(fields, "farmer"),
                        fields.getOrDefault("name", ""), fields.getOrDefault("category", ""),
                        number(fields, "photo"), number(fields, "price"), number(fields, "stock"));
                break;
            case "/api/delete":
                market.deleteProduct(number(fields, "id"));
                break;
            case "/api/cart":
                String action = fields.getOrDefault("action", "");
                int quantity = action.equals("set") ? number(fields, "quantity") : 0;
                market.changeQuantity(number(fields, "id"), action, quantity);
                break;
            case "/api/order":
                return Json.order(market.placeOrder(), 0);
            default:
                throw new IllegalArgumentException("Unknown action.");
        }
        return "{\"ok\":true}";
    }

    private static void handleApi(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String result;
        int status = 200;
        try {
            if (path.equals("/api/state") && exchange.getRequestMethod().equals("GET")) {
                Map<String, String> query = readFields(exchange.getRequestURI().getRawQuery());
                int farmer = query.containsKey("farmer") ? number(query, "farmer") : 0;
                List<Product> products = market.search(query.getOrDefault("q", ""),
                        query.getOrDefault("category", ""), farmer);
                result = Json.state(market, products, farmer, "true".equals(query.get("dashboard")));
            } else if (exchange.getRequestMethod().equals("POST")
                    && "AgriConnect".equals(exchange.getRequestHeaders().getFirst("X-Demo"))) {
                String body = new String(exchange.getRequestBody().readAllBytes(), UTF_8);
                result = update(path, readFields(body));
            } else {
                throw new IllegalArgumentException("Invalid marketplace request.");
            }
        } catch (IllegalArgumentException ex) {
            status = 400;
            result = "{\"error\":" + Json.quote(ex.getMessage()) + "}";
        }
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        send(exchange, status, "application/json; charset=utf-8", result.getBytes(UTF_8));
    }

    private static void serveFile(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        Path file = web.resolve(path.substring(1)).normalize();
        if (!file.startsWith(web) || !Files.isRegularFile(file)) {
            send(exchange, 404, "text/plain", "File not found".getBytes(UTF_8));
            return;
        }
        String type = "text/html; charset=utf-8";
        if (path.endsWith(".css")) type = "text/css; charset=utf-8";
        if (path.endsWith(".js")) type = "text/javascript; charset=utf-8";
        if (path.endsWith(".svg")) type = "image/svg+xml";
        if (path.endsWith(".png")) {
            type = "image/png";
            exchange.getResponseHeaders().set("Cache-Control", "max-age=3600");
        }
        send(exchange, 200, type, Files.readAllBytes(file));
    }

    private static void send(HttpExchange exchange, int status, String type, byte[] data) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", type);
        exchange.sendResponseHeaders(status, data.length);
        try (java.io.OutputStream out = exchange.getResponseBody()) {
            out.write(data);
        }
    }
}
