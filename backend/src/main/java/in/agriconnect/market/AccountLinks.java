package in.agriconnect.market;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.*;
import java.util.Base64;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import static in.agriconnect.market.MarketException.*;

@RestController
@RequestMapping("/api/v1/auth")
class AccountLinks {
    private final JdbcClient db;
    private final ApplicationEventPublisher events;
    private final LoginLimits limits;
    private final PasswordEncoder encoder;
    private final AccountStore accounts;
    private static final SecureRandom RANDOM = new SecureRandom();

    AccountLinks(JdbcClient db, ApplicationEventPublisher events, LoginLimits limits,
                 PasswordEncoder encoder, AccountStore accounts) {
        this.db=db;
        this.events=events;
        this.limits=limits;
        this.encoder=encoder;
        this.accounts=accounts;
    }

    record Address(@NotBlank @Email @Size(max=254) String email) {
        Address { email = AccountApi.normalize(email); }
        @Override public String toString() { return "[mail address]"; }
    }
    record Proof(@NotNull @Pattern(regexp="[A-Za-z0-9_-]{43}") String token,
                 @NotBlank @Size(min=15,max=128) String password, @Size(max=128) String confirmation) {
        @Override public String toString() { return "[account proof]"; }
    }
    static byte[] random(int size) {
        byte[] bytes = new byte[size];
        RANDOM.nextBytes(bytes);
        return bytes;
    }
    static byte[] digest(String input) {
        try { return MessageDigest.getInstance("SHA-256").digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
        catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(); }
    }
    void issue(long id, String email, String purpose) {
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(random(32));
        db.sql("""
            insert into account_links(user_id,purpose,digest,expires_at) values(?,?,?,now()+interval '30 minutes')
            on conflict(user_id,purpose) do update set digest=excluded.digest,expires_at=excluded.expires_at
            """).params(id,purpose,digest(token)).update();
        events.publishEvent(new AccountMail.Letter(email,purpose,token));
    }

    private void request(Address address, String purpose, String ip) {
        limits.link(ip,purpose+address.email());
        db.sql("""
            select id from users where lower(email)=? and enabled and not demo and password_hash is not null
              and (?='reset' or email_verified_at is null) for update
            """).params(address.email(),purpose).query(Long.class).optional()
            .ifPresent(id -> issue(id,address.email(),purpose));
    }

    @PostMapping("/resend") @Transactional @ResponseStatus(org.springframework.http.HttpStatus.ACCEPTED)
    public void resend(@Valid @RequestBody Address address, jakarta.servlet.http.HttpServletRequest req) {
        request(address,"verify",req.getRemoteAddr());
    }
    @PostMapping("/forgot") @Transactional @ResponseStatus(org.springframework.http.HttpStatus.ACCEPTED)
    public void forgot(@Valid @RequestBody Address address, jakarta.servlet.http.HttpServletRequest req) {
        request(address,"reset",req.getRemoteAddr());
    }

    // Lock the account first, then recheck expiry and consume atomically after waiting for the lock.
    private long consume(Proof input, String purpose, String ip) {
        limits.link(ip,java.util.HexFormat.of().formatHex(digest(input.token())));
        var hash = digest(input.token());
        long id = db.sql("""
            select id from users where enabled and not demo and id=(select user_id from account_links
                where digest=? and purpose=?) for update
            """).params(hash,purpose).query(Long.class).optional().orElseThrow(AccountLinks::badLink);
        if (db.sql("delete from account_links where digest=? and purpose=? and expires_at>clock_timestamp()")
                .params(hash,purpose).update()!=1) throw badLink();
        return id;
    }
    private static MarketException badLink() { return invalid("Invalid or expired link. Request a new email."); }

    @PostMapping("/verify") @Transactional @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void verify(@Valid @RequestBody Proof input, jakarta.servlet.http.HttpServletRequest req) {
        long id = consume(input,"verify",req.getRemoteAddr());
        // Requiring the original password prevents confirming an attacker-created account by clicking a link.
        if (!encoder.matches(input.password(), db.sql("select password_hash from users where id=?")
                .param(id).query(String.class).single())) throw invalid("Check your password or request a new link.");
        db.sql("update users set email_verified_at=now() where id=?").param(id).update();
    }

    @PostMapping("/reset") @Transactional @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void reset(@Valid @RequestBody Proof input, jakarta.servlet.http.HttpServletRequest req) {
        if (!input.password().equals(input.confirmation()) || input.password().codePointCount(0,input.password().length())<15)
            throw invalid("Use matching passwords of at least 15 characters.");
        long id = consume(input,"reset",req.getRemoteAddr());
        long version = db.sql("select auth_version from users where id=?").param(id).query(Long.class).single();
        accounts.changePassword(id,version,encoder.encode(input.password()));
        db.sql("delete from account_links where user_id=?").param(id).update();
        db.sql("update users set email_verified_at=coalesce(email_verified_at,now()) where id=?").param(id).update();
    }
}
