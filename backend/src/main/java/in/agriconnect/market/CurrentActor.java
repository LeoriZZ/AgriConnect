package in.agriconnect.market;

import in.agriconnect.security.Identity;
import org.springframework.stereotype.Component;

@Component
class CurrentActor {
    private final Customers customers;
    private final Farmers farmers;

    CurrentActor(Customers customers, Farmers farmers) {
        this.customers = customers;
        this.farmers = farmers;
    }

    private long id(String role) {
        var user = Identity.current();
        if (user == null || !role.equals(user.role())) throw MarketException.forbidden();
        return user.id();
    }

    Customer customer() {
        return customers.lockById(id("CUSTOMER")).orElseThrow(MarketException::forbidden);
    }

    Farmer farmer() {
        return farmers.findByIdAndUserEnabledTrue(id("FARMER")).orElseThrow(MarketException::forbidden);
    }
}
