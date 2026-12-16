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
    private final AccountStore accounts;
    private final PasswordEncoder encoder;
    private final RuntimeMode mode;
    private final Validator validator;

    AdminSetup(AccountStore accounts, PasswordEncoder encoder, RuntimeMode mode, Validator validator) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.mode = mode;
        this.validator = validator;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!args.containsOption("setup-admin")) return;
        var console = System.console();
        if (mode.demo() || console == null) throw new IllegalStateException("Use an interactive terminal without demo data.");
        String email = console.readLine("Administrator email: ");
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
            console.printf("Created administrator %d.%n",id);
        } finally {
            if (first != null) Arrays.fill(first,'\0');
            if (second != null) Arrays.fill(second,'\0');
        }
    }
}
