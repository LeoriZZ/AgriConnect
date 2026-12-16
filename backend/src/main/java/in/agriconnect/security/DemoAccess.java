package in.agriconnect.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Map;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** A fixed local fixture allowlist. Replace with the authenticated principal in Phase 3. */
@Component
public class DemoAccess {
    public static final String HEADER = "X-Demo-Actor";
    private static final Map<String, String> ACTORS = Map.of(
            "buyer-a", "buyer-a@demo.invalid", "buyer-b", "buyer-b@demo.invalid",
            "grower-a", "grower-a@demo.invalid", "grower-b", "grower-b@demo.invalid",
            "grower-c", "grower-c@demo.invalid", "grower-d", "grower-d@demo.invalid",
            "grower-e", "grower-e@demo.invalid", "grower-f", "grower-f@demo.invalid");

    private final boolean enabled;

    public DemoAccess(Environment env) {
        enabled = Arrays.equals(env.getActiveProfiles(), new String[]{"dev"})
                && "127.0.0.1".equals(env.getProperty("server.address"))
                && env.getProperty("app.demo", Boolean.class, false);
    }

    public boolean enabled() { return enabled; }

    public boolean local(HttpServletRequest request) {
        return enabled && "127.0.0.1".equals(request.getRemoteAddr())
                && ("127.0.0.1".equals(request.getServerName()) || "localhost".equals(request.getServerName()));
    }

    public String email(HttpServletRequest request) {
        String actor = request.getHeader(HEADER);
        return actor != null && local(request) ? ACTORS.get(actor) : null;
    }
}
