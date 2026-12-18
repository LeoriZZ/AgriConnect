package in.agriconnect.market;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static in.agriconnect.market.MarketApi.*;
import static in.agriconnect.market.MarketException.*;

@Service
@Transactional
class BasketService {
    private final CurrentActor actor;
    private final Carts carts;
    private final Wishes wishes;
    private final Products products;
    private final Addresses addresses;
    private final MarketQueries queries;

    BasketService(CurrentActor actor, Carts carts, Wishes wishes, Products products,
                  Addresses addresses, MarketQueries queries) {
        this.actor = actor;
        this.carts = carts;
        this.wishes = wishes;
        this.products = products;
        this.addresses = addresses;
        this.queries = queries;
    }

    Cart cart() { return cart(actor.customer().id); }

    private Cart cart(long customer) {
        var lines = carts.lines(customer).stream().map(item -> {
            var p = item.product;
            return new CartLine(p.id, p.name, p.unit, item.quantity, p.price,
                    Rules.subtotal(p.price, item.quantity),
                    p.available() && p.inventory.availableQty.compareTo(item.quantity) >= 0,
                    p.visible() ? new CartListing(p.name,p.farmer.slug,p.category.getSlug(),p.inventory.availableQty,
                            p.available(),p.images.stream().limit(1).map(i -> new Image(i.storageKey,i.altText)).toList()) : null);
        }).toList();
        var total = lines.stream().map(CartLine::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Cart(lines, Rules.checkAmount(total));
    }

    Cart change(long id, BigDecimal quantity, boolean add) {
        var buyer = actor.customer();
        queries.lockProducts(List.of(id));
        var product = product(id);
        var current = carts.findByCustomerIdAndProductId(buyer.id, id);
        if (!add && current.isEmpty()) throw missing("Cart item");
        var item = current.orElseGet(CartItem::new);
        if (add && current.isPresent()) quantity = quantity.add(item.quantity);
        Rules.checkPurchase(product, quantity);
        item.product = product;
        item.customer = buyer;
        item.quantity = quantity;
        carts.saveAndFlush(item);
        return cart(buyer.id);
    }

    void remove(long id) {
        var buyer = actor.customer();
        carts.delete(carts.findByCustomerIdAndProductId(buyer.id, id).orElseThrow(() -> missing("Cart item")));
    }

    void clear() { carts.clear(actor.customer().id); }

    private Product product(long id) {
        return products.findDetailedByIdAndArchivedFalse(id).filter(Product::visible).orElseThrow(() -> missing("Product"));
    }

    List<ProductView> wishlist() {
        return wishes.saved(actor.customer().id,org.springframework.data.domain.Pageable.unpaged()).stream().map(Product::view).toList();
    }

    Results<ProductView> saved(int page) {
        if (page<0 || page>100000) throw invalid("Invalid page.");
        long id=actor.customer().id;
        var items=wishes.saved(id,org.springframework.data.domain.PageRequest.of(page,12));
        return new Results<>(items.stream().map(Product::view).toList(),page,12,wishes.countByCustomerId(id));
    }

    List<Long> savedIds() { return wishes.ids(actor.customer().id); }

    void save(long id) {
        var buyer = actor.customer();
        if (wishes.findByCustomerIdAndProductId(buyer.id, id).isPresent()) return;
        var wish = new WishlistItem();
        wish.customer = buyer;
        wish.product = product(id);
        wishes.save(wish);
    }

    void forget(long id) {
        wishes.findByCustomerIdAndProductId(actor.customer().id, id).ifPresent(wishes::delete);
    }

    static Shipping shipping(Destination d) { return new Shipping(d.recipient, d.line1, d.city, d.state, d.pin); }

    List<AddressView> addresses() {
        return addresses.findByOwnerIdAndDeletedFalseOrderById(actor.customer().id).stream()
                .map(a -> new AddressView(a.id, shipping(a.destination), a.isDefault)).toList();
    }
}
