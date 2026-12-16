package in.agriconnect;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class AgriConnectApplication {
    public static void main(String[] args) {
        var context = SpringApplication.run(AgriConnectApplication.class, args);
        if (java.util.Arrays.asList(args).contains("--setup-admin")) context.close();
    }
}
