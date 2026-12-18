package in.agriconnect.security;

import in.agriconnect.config.WebProperties;
import in.agriconnect.market.AccountStore;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.cors.*;

@Configuration
@EnableConfigurationProperties(WebProperties.class)
public class SecurityConfig {
    static void problem(HttpServletResponse response, int code) throws IOException {
        response.setStatus(code);
        response.setContentType("application/problem+json");
        String message = code == 401 ? "Sign in required." : "Access denied.";
        response.getWriter().write("{\"status\":" + code + ",\"detail\":\"" + message + "\"}");
    }

    @Bean
    PasswordEncoder passwords() {
        return new Pbkdf2PasswordEncoder("", 16, 600000,
                Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
    }

    @Bean
    HttpSessionSecurityContextRepository sessions() {
        var sessions = new HttpSessionSecurityContextRepository();
        sessions.setDisableUrlRewriting(true);
        return sessions;
    }

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, WebProperties properties, RuntimeMode mode,
            @org.springframework.beans.factory.annotation.Value("${server.servlet.session.cookie.name}") String cookieName,
            HttpSessionSecurityContextRepository sessions, AccountStore accounts) throws Exception {
        if (!mode.development() && properties.origins().stream().anyMatch(o -> !o.startsWith("https://")))
            throw new IllegalStateException("Production origins require HTTPS.");
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(properties.origins());
        cors.setAllowCredentials(true);
        cors.setAllowedMethods(List.of("GET","PUT","POST","DELETE"));
        cors.setAllowedHeaders(List.of("Accept","Content-Type","X-CSRF-TOKEN"));
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**",cors);

        return http
            .exceptionHandling(errors -> errors
                    .authenticationEntryPoint((req,res,e) -> problem(res,401))
                    .accessDeniedHandler((req,res,e) -> problem(res,403)))
            .securityContext(context -> context.securityContextRepository(sessions))
            .requestCache(cache -> cache.disable())
            .cors(config -> config.configurationSource(source))
            // Default session-backed CSRF validation applies to login, registration, logout and all writes.
            .logout(logout -> logout.logoutUrl("/api/v1/auth/logout")
                    .invalidateHttpSession(true).deleteCookies(cookieName)
                    .logoutSuccessHandler((req,res,auth) -> res.setStatus(204)))
            .addFilterBefore(new SessionCheck(accounts), AuthorizationFilter.class)
            .authorizeHttpRequests(routes -> routes
                .requestMatchers(HttpMethod.GET, "/api/v1/seasons","/api/v1/harvest","/api/v1/compare/*","/api/v1/health", "/api/v1/categories", "/api/v1/auth/csrf", "/api/v1/auth/session",
                        "/api/v1/farm-options","/api/v1/farmers","/api/v1/environment","/api/v1/media/*","/api/v1/products/*/reviews", "/api/v1/products", "/api/v1/products/*", "/api/v1/farmers/*", "/api/v1/farmers/*/products").permitAll()
                .requestMatchers(HttpMethod.POST,"/api/v1/auth/login","/api/v1/auth/register",
                        "/api/v1/auth/resend","/api/v1/auth/forgot","/api/v1/auth/verify","/api/v1/auth/reset").permitAll()
                .requestMatchers(HttpMethod.GET,"/swagger-ui.html","/swagger-ui/**","/v3/api-docs","/v3/api-docs/**")
                    .access((auth,ctx) -> new AuthorizationDecision(mode.docs(ctx.getRequest())))
                .requestMatchers("/api/v1/auth/me","/api/v1/auth/password","/api/v1/me/profile","/api/v1/me/notifications/**").authenticated()
                .requestMatchers("/api/v1/me/promotions/**").hasAnyRole("FARMER","ADMIN")
                .requestMatchers("/api/v1/me/bulk/**").hasAnyRole("FARMER","CUSTOMER")
                .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/v1/me/images/**","/api/v1/me/farm","/api/v1/me/products/**","/api/v1/me/sales",
                        "/api/v1/me/inventory/**","/api/v1/me/received-orders/**").hasRole("FARMER")
                .requestMatchers("/api/v1/me/favourites/**","/api/v1/me/discount","/api/v1/me/reviews/**","/api/v1/me/cart/**","/api/v1/me/orders/**","/api/v1/me/wishlist/**",
                        "/api/v1/me/addresses/**").hasRole("CUSTOMER")
                .anyRequest().denyAll())
            .build();
    }
}
