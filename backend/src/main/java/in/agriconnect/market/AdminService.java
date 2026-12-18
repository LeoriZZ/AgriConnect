package in.agriconnect.market;

import in.agriconnect.security.Identity;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static in.agriconnect.market.AccountApi.*;
import static in.agriconnect.market.MarketApi.Results;
import static in.agriconnect.market.MarketException.*;

@Service
@Transactional
class AdminService {
    private final AdminRepository admin;
    private final AccountStore accounts;
    private final Farmers farmers;
    private final MarketQueries locks;
    private final Products products;

    private final Inbox inbox;
    AdminService(Inbox inbox,AdminRepository admin, AccountStore accounts, Farmers farmers, MarketQueries locks, Products products) {
        this.inbox=inbox;
        this.admin = admin;
        this.accounts = accounts;
        this.farmers = farmers;
        this.locks = locks;
        this.products = products;
    }

    private void pageBounds(int page, int size) {
        if (page < 0 || page > 100000 || size < 1 || size > 50) throw invalid("Invalid page or size.");
    }

    Results<UserView> users(String q, Role role, Status status, int page, int size) {
        pageBounds(page,size);
        if (q.length() > 254) throw invalid("Search text is too long.");
        return admin.users(q.strip(),role,status,page,size);
    }

    UserView state(long id, StateChange change) {
        if (accounts.user(id).role() == Role.ADMIN) throw forbidden();
        admin.state(id,change.status() == Status.ACTIVE);
        admin.audit(change.status().name(),"USER",id,change.reason());
        return accounts.user(id);
    }

    Results<FarmView> applications(String q, Verification status, int page, int size) {
        pageBounds(page,size);
        if (q.length()>120) throw invalid("Search text too long.");
        var records = farmers.applications(q.strip(),status.name(),PageRequest.of(page,size));
        return new Results<>(records.map(ProfileService::view).getContent(),page,size,records.getTotalElements());
    }

    FarmView review(long id, Review review) {
        if (review.decision() == Verification.PENDING) throw invalid("Approve or reject the application.");
        accounts.lockFarm(id);
        Farmer f = farmers.findByIdAndUserEnabledTrue(id).orElseThrow(() -> missing("Farm"));
        if (f.user.demo || review.decision().name().equals(f.verificationStatus)) throw conflict("Invalid review.");
        if (review.decision() == Verification.APPROVED && f.description.isBlank()) {
            throw conflict("Farmer must complete the storefront first.");
        }
        f.verified = review.decision() == Verification.APPROVED;
        f.verificationStatus = review.decision().name();
        f.verificationReason = review.reason().strip();
        f.reviewedBy = Identity.current().id();
        f.reviewedAt = Instant.now();
        inbox.send(id,"Farm verification · "+f.verificationStatus,"farmer/storefront");
        admin.audit(f.verificationStatus,"FARMER",id,f.verificationReason);
        return ProfileService.view(f);
    }

    void moderate(long id, Moderation input) {
        locks.lockProducts(List.of(id));
        var p = products.findDetailedByIdAndArchivedFalse(id).orElseThrow(() -> missing("Product"));
        if (p.moderated == input.hidden()) throw conflict("Listing is already in this state.");
        p.moderated = input.hidden();
        inbox.send(p.farmer.id,p.name+(p.moderated ? " was hidden" : " was restored"),"farmer/products");
        admin.audit(p.moderated ? "HIDE" : "RESTORE","PRODUCT",id,input.reason());
    }

    Metrics metrics() { return admin.metrics(); }
}
