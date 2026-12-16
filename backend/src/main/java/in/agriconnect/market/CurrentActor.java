package in.agriconnect.market;

import in.agriconnect.security.DemoAccess;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import static in.agriconnect.market.MarketException.*;

@Component
class CurrentActor {
    private final DemoAccess demo;
    private final HttpServletRequest request;
    private final Customers customers;
    private final Farmers farmers;

    CurrentActor(DemoAccess demo, HttpServletRequest request, Customers customers, Farmers farmers) {
        this.demo = demo;
        this.request = request;
        this.customers = customers;
        this.farmers = farmers;
    }

    private String email() {
        var email = demo.email(request);
        if (email == null) throw forbidden();
        return email;
    }

    // Serialize cart mutations and checkout for the same customer.
    Customer customer() {
        return customers.lockByEmail(email()).orElseThrow(MarketException::forbidden);
    }

    Farmer farmer() {
        return farmers.findByUserEmailAndUserDemoTrueAndUserEnabledTrueAndVerifiedTrue(email())
                .orElseThrow(MarketException::forbidden);
    }
}
