package in.agriconnect;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class AgriConnectApplication {
    public static void main(String[] args) {
        var context = SpringApplication.run(AgriConnectApplication.class, args);
        if (java.util.Arrays.stream(args).anyMatch(a -> a.equals("--setup-admin") || a.equals("--enroll-admin"))) context.close();
    }
}
