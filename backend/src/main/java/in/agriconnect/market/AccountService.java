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

    AccountService(AccountStore accounts, PasswordEncoder passwords, LoginLimits limits, RuntimeMode mode) {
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
        long id = accounts.create(name,input.email(),input.phone(),hash(input.password(),input.confirmation()),role);
        accounts.createProfile(id,role,name);
        return accounts.user(id);
    }

    Identity login(Login input, String ip) {
        limits.reserve(ip,input.email());
        var row = accounts.credentials(input.email());
        boolean valid = passwords.matches(input.password(),row.map(AccountStore.Credentials::hash).orElse(dummy));
        if (!valid || row.isEmpty() || !row.get().enabled()) throw unauthorized();
        limits.success(ip,input.email());
        var user = row.get();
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
        var checked = login(new Login(email,input.currentPassword()),ip);
        if (!checked.equals(identity)) throw forbidden();
        if (input.password().equals(input.currentPassword())) throw invalid("Choose a different password.");
        accounts.changePassword(identity.id(),identity.version(),hash(input.password(),input.confirmation()));
    }
}
