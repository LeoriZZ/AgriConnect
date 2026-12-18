package in.agriconnect.market;

import in.agriconnect.security.Identity;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import static in.agriconnect.market.AccountApi.*;

@RestController
@RequestMapping("/api/v1")
public class AuthController {
    private final AccountService service;
    private final HttpSessionSecurityContextRepository sessions;

    AuthController(AccountService service, HttpSessionSecurityContextRepository sessions) {
        this.service = service;
        this.sessions = sessions;
    }

    @GetMapping("/auth/csrf")
    public Token csrf(CsrfToken token) { return new Token(token.getToken()); }

    @PostMapping("/auth/register")
    public org.springframework.http.ResponseEntity<UserView> register(@Valid @RequestBody Register input, HttpServletRequest request) {
        var result = service.register(input, request.getRemoteAddr());
        return result==null ? org.springframework.http.ResponseEntity.accepted().build()
                : org.springframework.http.ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @PostMapping("/auth/login")
    public UserView login(@Valid @RequestBody Login input, HttpServletRequest request, HttpServletResponse response) {
        Identity user = service.login(input,request.getRemoteAddr());
        // Discard the entire pre-login session, including its CSRF token.
        invalidate(request);
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(user.authenticated());
        SecurityContextHolder.setContext(context);
        sessions.saveContext(context,request,response);
        return service.current();
    }

    @GetMapping({"/auth/me","/me/profile"})
    public UserView current() { return service.current(); }

    @GetMapping("/auth/session")
    public org.springframework.http.ResponseEntity<UserView> restore() {
        return Identity.current() == null ? org.springframework.http.ResponseEntity.noContent().build()
                : org.springframework.http.ResponseEntity.ok(service.current());
    }

    @PutMapping("/me/profile")
    public UserView update(@Valid @RequestBody Profile input) { return service.update(input); }

    @PutMapping("/auth/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void password(@Valid @RequestBody PasswordChange input, HttpServletRequest request) {
        service.change(input,request.getRemoteAddr());
        invalidate(request);
    }

    private void invalidate(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) session.invalidate();
        SecurityContextHolder.clearContext();
    }
}
