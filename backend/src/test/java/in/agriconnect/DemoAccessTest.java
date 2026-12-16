package in.agriconnect;

import in.agriconnect.security.DemoAccess;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import static org.junit.jupiter.api.Assertions.*;

class DemoAccessTest {
    @Test void requiresExactlyDevAndLoopback() {
        var env = new MockEnvironment().withProperty("app.demo", "true").withProperty("server.address", "127.0.0.1");
        assertFalse(new DemoAccess(env).enabled());
        env.setActiveProfiles("prod");
        assertFalse(new DemoAccess(env).enabled());
        env.setActiveProfiles("dev", "prod");
        assertFalse(new DemoAccess(env).enabled());
        env.setActiveProfiles("dev");
        var access = new DemoAccess(env);
        assertTrue(access.enabled());
        var request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        request.setServerName("localhost");
        request.addHeader(DemoAccess.HEADER,"buyer-a");
        assertNotNull(access.email(request));
        request.setServerName("other.invalid");
        assertNull(access.email(request));
        request.setServerName("localhost");
        request.setRemoteAddr("192.0.2.1");
        assertNull(access.email(request));
        env.setProperty("server.address","0.0.0.0");
        assertFalse(new DemoAccess(env).enabled());
    }
}
