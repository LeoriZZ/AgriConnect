package in.agriconnect.config;

import java.net.URI;
import java.util.Arrays;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;

/** Check the effective URL before Hikari or Flyway makes its first connection. */
@Configuration(proxyBeanMethods = false)
@Profile("prod")
class ProductionDatabase {
    @Bean
    static BeanFactoryPostProcessor checkConnection(Environment environment) {
        return factory -> validate(environment.getRequiredProperty("spring.datasource.url"),
                environment.getProperty("server.address",""));
    }

    static void validate(String jdbc, String bindAddress) {
        try {
            if (jdbc.startsWith("jdbc:postgresql://")) {
                var uri = URI.create(jdbc.substring(5));
                var params = Arrays.asList((uri.getRawQuery()==null ? "" : uri.getRawQuery()).split("&"));
                // Only the loopback integration test may omit TLS on a local connection.
                boolean local = "127.0.0.1".equals(bindAddress) && "127.0.0.1".equals(uri.getHost())
                        && uri.getRawQuery()==null;
                boolean verified = params.stream().filter("sslmode=verify-full"::equals).count()==1
                        && params.stream().allMatch(p -> p.equals("sslmode=verify-full") || p.startsWith("sslrootcert="));
                if (uri.getHost()!=null && uri.getRawUserInfo()==null && uri.getRawFragment()==null
                        && uri.getPath().matches("/[a-zA-Z0-9_-]+") && (local || verified)) return;
            }
        } catch (IllegalArgumentException ignored) {
            // Avoid including connection strings in errors.
        }
        throw new IllegalStateException("Use a PostgreSQL URL with sslmode=verify-full and separate credentials.");
    }
}
