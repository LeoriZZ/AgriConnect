package in.agriconnect.market;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static in.agriconnect.market.AccountApi.*;
import static in.agriconnect.market.MarketApi.AddressView;
import static in.agriconnect.market.MarketException.*;

@Service
@Transactional
class ProfileService {
    private final CurrentActor actor;
    private final Addresses addresses;
    private final AccountStore accounts;

    ProfileService(CurrentActor actor, Addresses addresses, AccountStore accounts) {
        this.actor = actor;
        this.addresses = addresses;
        this.accounts = accounts;
    }

    private Address owned(long id, long buyer) {
        return addresses.findByIdAndOwnerIdAndDeletedFalse(id,buyer).orElseThrow(() -> missing("Address"));
    }

    private AddressView view(Address a) {
        return new AddressView(a.id,BasketService.shipping(a.destination),a.isDefault);
    }

    AddressView save(Long id, AddressInput input) {
        Customer buyer = actor.customer();
        Address a = id == null ? new Address() : owned(id,buyer.id);
        if (id == null) {
            a.owner = buyer.user;
            a.isDefault = addresses.findByOwnerIdAndDeletedFalseOrderById(buyer.id).isEmpty();
        }
        var d = new Destination();
        d.recipient = input.recipient().strip();
        d.line1 = input.line1().strip();
        d.city = input.city().strip();
        d.state = input.state().strip();
        d.pin = input.pin();
        a.destination = d;
        return view(addresses.saveAndFlush(a));
    }

    AddressView select(long id) {
        var buyer = actor.customer();
        var selected = owned(id,buyer.id);
        var rows = addresses.findByOwnerIdAndDeletedFalseOrderById(buyer.id);
        rows.forEach(a -> a.isDefault = false);
        addresses.flush(); // Satisfy the partial unique index before promoting the next default.
        selected.isDefault = true;
        return view(selected);
    }

    void remove(long id) {
        var buyer = actor.customer();
        var address = owned(id,buyer.id);
        boolean primary = address.isDefault;
        address.isDefault = false;
        address.deleted = true;
        addresses.flush();
        if (primary) addresses.findByOwnerIdAndDeletedFalseOrderById(buyer.id).stream()
                .findFirst().ifPresent(next -> next.isDefault = true);
    }

    FarmView farm() { return view(actor.farmer()); }

    static FarmView view(Farmer f) {
        return new FarmView(f.id,f.user.fullName,f.slug,f.farmName,f.description,f.location,f.city,
                f.district,f.state,f.specialties,Contact.valueOf(f.contactPreference),
                Verification.valueOf(f.verificationStatus),f.verificationReason,f.publicName,f.latitude,f.longitude);
    }

    FarmView edit(FarmInput input) {
        accounts.lockFarm(in.agriconnect.security.Identity.current().id());
        Farmer f = actor.farmer();
        if (input.contactPreference() == Contact.PHONE && accounts.user(f.id).phone() == null) {
            throw invalid("Add a phone number before choosing phone contact.");
        }
        f.farmName = input.farmName().strip();
        f.description = input.description().strip();
        f.location = input.location().strip();
        f.city = input.city().strip();
        f.district = input.district().strip();
        f.state = input.state().strip();
        if ((input.latitude()==null)!=(input.longitude()==null)) throw invalid("Supply both approximate coordinates.");
        f.latitude = input.latitude()==null ? null : input.latitude().setScale(1,java.math.RoundingMode.HALF_UP);
        f.longitude = input.longitude()==null ? null : input.longitude().setScale(1,java.math.RoundingMode.HALF_UP);
        f.publicName = input.publicName();
        f.specialties = input.specialties().strip();
        f.contactPreference = input.contactPreference().name();
        // Resubmission always needs a fresh review. Existing orders remain accessible.
        f.verified = false;
        f.verificationStatus = "PENDING";
        f.verificationReason = null;
        f.reviewedBy = null;
        f.reviewedAt = null;
        return view(f);
    }
}
