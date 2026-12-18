package in.agriconnect.market;

import in.agriconnect.security.Identity;
import in.agriconnect.security.RuntimeMode;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static in.agriconnect.market.AccountApi.*;
import static in.agriconnect.market.MarketException.*;

@Service
class AccountService {
    private final AccountStore accounts;
    private final PasswordEncoder passwords;
    private final LoginLimits limits;
    private final RuntimeMode mode;
    private final String dummy;
    private final AccountLinks links;
    private final AdminFactors factors;

    AccountService(AccountStore accounts, PasswordEncoder passwords, LoginLimits limits, RuntimeMode mode, AccountLinks links, AdminFactors factors) {
        this.links=links;
        this.factors=factors;
        this.accounts = accounts;
        this.passwords = passwords;
        this.limits = limits;
        this.mode = mode;
        dummy = passwords.encode(UUID.randomUUID().toString());
    }

    private String hash(String password, String confirmation) {
        if (!password.equals(confirmation)) throw invalid("Passwords do not match.");
        if (password.codePointCount(0,password.length()) < 15) throw invalid("Use at least 15 characters.");
        return passwords.encode(password);
    }

    @Transactional
    public UserView register(Register input, String ip) {
        if (mode.demo()) throw forbidden();
        limits.registration(ip);
        Role role = Role.valueOf(input.role().name());
        String name = input.fullName().strip();
        String encoded=hash(input.password(),input.confirmation());
        long id;
        try { id=accounts.create(name,input.email(),input.phone(),encoded,role); }
        catch(MarketException ex) {
            if(mode.development() || ex.status()!=org.springframework.http.HttpStatus.CONFLICT) throw ex;
            return null;
        }
        accounts.createProfile(id,role,name);
        links.issue(id,input.email(),"verify");
        return mode.development() ? accounts.user(id) : null;
    }

    Identity login(Login input, String ip) {
        limits.reserve(ip,input.email());
        var row = accounts.credentials(input.email());
        boolean valid = passwords.matches(input.password(),row.map(AccountStore.Credentials::hash).orElse(dummy));
        if (!valid || row.isEmpty() || !row.get().enabled()) throw unauthorized();
        var user = row.get();
        if (!mode.development() && !user.verified()) throw unauthorized();
        if (user.role()==Role.ADMIN) factors.check(user.id(),input.factor());
        limits.success(ip,input.email());
        return new Identity(user.id(),user.role().name(),user.version());
    }

    UserView current() { return accounts.user(Identity.current().id()); }

    @Transactional
    public UserView update(Profile profile) {
        accounts.updateProfile(Identity.current().id(),profile);
        return current();
    }

    public void change(PasswordChange input, String ip) {
        var identity = Identity.current();
        String email = current().email();
        limits.reserve(ip,email);
        var row=accounts.credentials(email).orElseThrow(MarketException::unauthorized);
        if (!passwords.matches(input.currentPassword(),row.hash())) throw unauthorized();
        limits.success(ip,email);
        if (input.password().equals(input.currentPassword())) throw invalid("Choose a different password.");
        accounts.changePassword(identity.id(),identity.version(),hash(input.password(),input.confirmation()));
    }
}
