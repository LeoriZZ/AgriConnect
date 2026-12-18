package in.agriconnect;

import in.agriconnect.security.RuntimeMode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import static org.junit.jupiter.api.Assertions.*;

class DemoAccessTest {
    @Test void rejectsInsecureProductionCookiesAndMixedDemoSettings() {
        var env = new MockEnvironment().withProperty("server.servlet.session.cookie.secure","false");
        env.setActiveProfiles("prod");
        assertThrows(IllegalStateException.class, () -> new RuntimeMode(env));
        env.setActiveProfiles("dev");
        env.setProperty("server.address","127.0.0.1");
        env.setProperty("DEV_SCHEMA","agri_demo");
        assertThrows(IllegalStateException.class, () -> new RuntimeMode(env));
    }

    @Test void requiresExactlyDevAndLoopback() {
        var env = new MockEnvironment().withProperty("app.demo","true").withProperty("server.address","127.0.0.1");
        assertThrows(IllegalStateException.class, () -> new RuntimeMode(env));
        env.setActiveProfiles("prod");
        assertThrows(IllegalStateException.class, () -> new RuntimeMode(env));
        env.setActiveProfiles("dev","prod");
        assertThrows(IllegalStateException.class, () -> new RuntimeMode(env));
        env.setActiveProfiles("dev");
        var mode = new RuntimeMode(env);
        assertTrue(mode.demo());
        var request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        request.setServerName("localhost");
        assertTrue(mode.docs(request));
        request.setServerName("other.invalid");
        assertFalse(mode.docs(request));
        request.setServerName("localhost");
        request.setRemoteAddr("192.0.2.1");
        assertFalse(mode.docs(request));
        env.setProperty("server.address","0.0.0.0");
        assertThrows(IllegalStateException.class, () -> new RuntimeMode(env));
    }

    @Test void productionRejectsLocalSecretsOpenDocsAndCookieOverrides() {
        for (var property : new String[]{"LAB_ADMIN","DEV_SCHEMA","springdoc.api-docs.enabled",
                "springdoc.swagger-ui.enabled","server.servlet.session.cookie.same-site","server.servlet.session.cookie.http-only"}) {
            var env = new MockEnvironment().withProperty(property,property.endsWith("http-only")?"false":"true");
            env.setActiveProfiles("prod");
            assertThrows(IllegalStateException.class, () -> new RuntimeMode(env), property);
        }
    }

    @Test void writableDemoCannotUsePublicProductionOrPreview() {
        var env = new MockEnvironment().withProperty("AGRI_LAB","true")
                .withProperty("server.address","127.0.0.1").withProperty("DEV_SCHEMA","agri_lab");
        env.setActiveProfiles("prod");
        assertThrows(IllegalStateException.class, () -> new RuntimeMode(env));
        env.setActiveProfiles("dev");
        assertTrue(new RuntimeMode(env).lab());
        env.setProperty("DEMO_MODE","true");
        assertThrows(IllegalStateException.class, () -> new RuntimeMode(env));
        env.setProperty("DEMO_MODE","false");
        env.setProperty("DEV_SCHEMA","public");
        assertThrows(IllegalStateException.class, () -> new RuntimeMode(env));
    }
}
