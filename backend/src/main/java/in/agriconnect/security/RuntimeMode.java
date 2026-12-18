package in.agriconnect.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class RuntimeMode {
    private final boolean dev;
    private final boolean demo;
    private final boolean lab;

    public RuntimeMode(Environment env) {
        dev = Arrays.equals(env.getActiveProfiles(), new String[]{"dev"})
                && "127.0.0.1".equals(env.getProperty("server.address"));
        demo = env.getProperty("app.demo",Boolean.class,false) || env.getProperty("DEMO_MODE",Boolean.class,false);
        lab = env.getProperty("AGRI_LAB",Boolean.class,false);
        String schema = env.getProperty("DEV_SCHEMA", "");
        if (lab != schema.matches("agri_lab|it_lab_[0-9a-f]{32}") || lab && (!dev || demo))
            throw new IllegalStateException("Writable samples require an isolated loopback lab.");
        if (!dev && (!schema.isBlank() || env.containsProperty("LAB_ADMIN")
                || !env.getProperty("server.servlet.session.cookie.http-only", Boolean.class, true)
                || !"lax".equalsIgnoreCase(env.getProperty("server.servlet.session.cookie.same-site","lax"))
                || env.getProperty("springdoc.api-docs.enabled", Boolean.class, false)
                || env.getProperty("springdoc.swagger-ui.enabled", Boolean.class, false))) {
            throw new IllegalStateException("Unsafe production credentials, schema, session or documentation configuration.");
        }
        boolean demoSchema = "agri_demo".equalsIgnoreCase(env.getProperty("DEV_SCHEMA"));
        if (demoSchema && !demo || !dev && (demo || Arrays.asList(env.getActiveProfiles()).contains("dev")
                || !env.getProperty("server.servlet.session.cookie.secure",Boolean.class,true))) {
            throw new IllegalStateException("Unsafe development or cookie settings outside loopback development");
        }
    }

    public boolean development() { return dev; }
    public boolean lab() { return lab; }
    public boolean demo() { return demo; }

    public boolean docs(HttpServletRequest request) {
        return dev && "127.0.0.1".equals(request.getRemoteAddr())
                && ("127.0.0.1".equals(request.getServerName()) || "localhost".equals(request.getServerName()));
    }
}
