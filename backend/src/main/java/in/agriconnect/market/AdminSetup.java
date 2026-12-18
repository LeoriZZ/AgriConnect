package in.agriconnect.market;

import in.agriconnect.security.RuntimeMode;
import jakarta.validation.Validator;
import java.util.Arrays;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import static in.agriconnect.market.AccountApi.*;

@Component
class AdminSetup implements ApplicationRunner {
    private final AdminFactors factors;
    private final AccountStore accounts;
    private final PasswordEncoder encoder;
    private final RuntimeMode mode;
    private final Validator validator;

    AdminSetup(AdminFactors factors, AccountStore accounts, PasswordEncoder encoder, RuntimeMode mode, Validator validator) {
        this.accounts = accounts;
        this.factors = factors;
        this.encoder = encoder;
        this.mode = mode;
        this.validator = validator;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean enroll=args.containsOption("enroll-admin");
        if (!enroll && !args.containsOption("setup-admin")) return;
        var console = System.console();
        if (mode.demo() || console == null) throw new IllegalStateException("Use an interactive terminal without demo data.");
        String email = AccountApi.normalize(console.readLine("Administrator email: "));
        if (enroll) {
            var row=accounts.credentials(email).orElseThrow(MarketException::unauthorized);
            char[] password=console.readPassword("Current password: ");
            try {
                if (row.role()!=Role.ADMIN || !row.enabled() || !encoder.matches(new String(password),row.hash()))
                    throw MarketException.unauthorized();
                activate(console,row.id());
            } finally { Arrays.fill(password,'\0'); }
            return;
        }
        char[] first = console.readPassword("New password (15-128 characters): ");
        char[] second = console.readPassword("Confirm password: ");
        try {
            if (first == null || second == null) throw new IllegalArgumentException("Setup cancelled.");
            var input = new Register("Administrator",email,new String(first),new String(second),null,RegistrationRole.CUSTOMER);
            if (!validator.validate(input).isEmpty() || !input.password().equals(input.confirmation())
                    || input.password().codePointCount(0,input.password().length()) < 15) {
                throw new IllegalArgumentException("Check email, password length and confirmation.");
            }
            long id = accounts.provisionAdmin(input.email(),encoder.encode(input.password()));
            activate(console,id);
        } finally {
            if (first != null) Arrays.fill(first,'\0');
            if (second != null) Arrays.fill(second,'\0');
        }
    }
    private void activate(java.io.Console console, long id) {
        byte[] seed=AccountLinks.random(20);
        console.printf("Private setup key (TOTP, SHA1, 6 digits, 30s) %s%n",AdminFactors.base32(seed));
        var codes=factors.enroll(id,seed,new String(console.readPassword("Prove enrollment with a current code: ")));
        console.printf("Save these one-use recovery codes offline. Clear this terminal after setup.%n");
        codes.forEach(code->console.printf("%s%n",code));
        console.printf("Request email verification before first production login. Wait for the next code.%n");
    }
}
