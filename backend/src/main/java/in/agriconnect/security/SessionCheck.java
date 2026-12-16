package in.agriconnect.security;

import in.agriconnect.market.AccountStore;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Revalidate sessions against the current account before authorization, including after reactivation. */
final class SessionCheck extends OncePerRequestFilter {
    private final AccountStore accounts;
    SessionCheck(AccountStore accounts) { this.accounts = accounts; }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        var identity = Identity.current();
        if (identity != null && !accounts.current(identity.id(), identity.role(), identity.version())) {
            var session = request.getSession(false);
            if (session != null) session.invalidate();
            SecurityContextHolder.clearContext();
            SecurityConfig.problem(response, 401);
            return;
        }
        chain.doFilter(request,response);
    }
}
