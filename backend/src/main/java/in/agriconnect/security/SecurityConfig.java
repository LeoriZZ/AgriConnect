package in.agriconnect.security;

import in.agriconnect.config.WebProperties;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.security.web.SecurityFilterChain;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableConfigurationProperties(WebProperties.class)
public class SecurityConfig {
    private static void denied(HttpServletResponse response) throws IOException {
        response.setStatus(403);
        response.setContentType("application/problem+json");
        response.getWriter().write("""
                {"status":403,"title":"Forbidden","detail":"Access denied."}
                """);
    }

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, WebProperties properties, DemoAccess demo) throws Exception {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(properties.origins());
        cors.setAllowedMethods(demo.enabled() ? List.of("GET", "PUT", "POST", "DELETE") : List.of("GET"));
        cors.setAllowedHeaders(List.of("Accept", "Content-Type", DemoAccess.HEADER));
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);

        RequestMatcher fixture = request -> request.getRequestURI().startsWith("/api/v1/")
                && demo.email(request) != null;
        return http
            .exceptionHandling(errors -> errors
                    .authenticationEntryPoint((request, response, error) -> denied(response))
                    .accessDeniedHandler((request, response, error) -> denied(response)))
            .csrf(csrf -> csrf.ignoringRequestMatchers(fixture))
            .cors(config -> config.configurationSource(source))
            .sessionManagement(config -> config.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(routes -> routes
                .requestMatchers(HttpMethod.GET, "/api/v1/health", "/api/v1/categories").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/products", "/api/v1/products/*",
                        "/api/v1/farmers/*", "/api/v1/farmers/*/products").permitAll()
                .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**")
                    .access((auth, ctx) -> new AuthorizationDecision(demo.local(ctx.getRequest())))
                .requestMatchers("/api/v1/me/**")
                    .access((auth, ctx) -> new AuthorizationDecision(fixture.matches(ctx.getRequest())))
                .anyRequest().denyAll())
            .build();
    }
}
