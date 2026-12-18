package in.agriconnect.market;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static in.agriconnect.market.MarketApi.*;
import static in.agriconnect.market.MarketException.*;

@Service
@Transactional
class OrderService {
    private final CurrentActor actor;
    private final Addresses addresses;
    private final Carts carts;
    private final Orders orders;
    private final Products products;
    private final MarketQueries queries;

    private final Promotions promotions;
    private final Inbox inbox;

    OrderService(Inbox inbox,Promotions promotions,CurrentActor actor, Addresses addresses, Carts carts, Orders orders,
                 Products products, MarketQueries queries) {
        this.inbox=inbox;
        this.promotions=promotions;
        this.actor = actor;
        this.addresses = addresses;
        this.carts = carts;
        this.orders = orders;
        this.products = products;
        this.queries = queries;
    }

    OrderView checkout(Checkout input) {
        Customer customer = actor.customer();
        var replay = orders.findByCustomerIdAndIdempotencyKey(customer.id, input.idempotencyKey());
        if (replay.isPresent()) {
            Purchase existing = replay.get();
            if (!existing.address.getId().equals(input.addressId())) throw conflict("Key used with another address.");
            if(!java.util.Objects.equals(input.coupon(),existing.coupon)) throw conflict("Key used with a different promotion.");
            return view(existing, null);
        }

        Address address = addresses.findByIdAndOwnerIdAndDeletedFalse(input.addressId(), customer.id)
                .orElseThrow(() -> missing("Address"));
        List<Long> ids = carts.productIds(customer.id);
        if (ids.isEmpty()) throw conflict("Your cart is empty.");
        queries.lockProducts(ids);

        var order = new Purchase();
        order.publicId = UUID.randomUUID();
        order.idempotencyKey = input.idempotencyKey();
        order.customer = customer;
        order.address = address;
        order.shipping = new OrderAddress();
        order.shipping.order = order;
        order.shipping.destination = address.destination.copy();
        order.total = BigDecimal.ZERO;

        // Row locks are held until commit. Even a late line or SQL failure rolls back every write.
        var lines = carts.lines(customer.id);
        if (lines.size() != ids.size()) throw conflict("Some listings are incomplete.");
        for (var line : lines) {
            var p = line.product;
            Rules.checkPurchase(p, line.quantity);
            var item = new OrderItem();
            item.order = order;
            item.product = p;
            item.productId = p.id;
            item.farmer = p.farmer;
            item.name = p.name;
            item.unit = p.unit;
            item.quantity = line.quantity;
            item.price = p.price;
            item.subtotal = Rules.subtotal(p.price, item.quantity);
            item.status = Status.PENDING;
            order.items.add(item);
            order.total = Rules.checkAmount(order.total.add(item.subtotal));
            boolean above = p.inventory.availableQty.compareTo(p.inventory.lowStockThreshold)>0;
            p.inventory.availableQty = p.inventory.availableQty.subtract(item.quantity);
            if(above && p.inventory.availableQty.compareTo(p.inventory.lowStockThreshold)<=0)
                inbox.send(p.farmer.id,"Low stock · "+p.name,"farmer/inventory");
            p.touch();
        }
        promotions.apply(order,input.coupon());
        orders.saveAndFlush(order);
        inbox.send(customer.id,"Order placed · ₹"+order.total,"account/orders/"+order.publicId);
        order.items.stream().map(i->i.farmer.id).distinct().forEach(id->
            inbox.send(id,"New order · "+order.publicId.toString().substring(0,8),"farmer/orders"));
        carts.clear(customer.id);
        return view(order, null);
    }

    Results<OrderView> page(int page, boolean received, String q, String status, String from, String until) {
        if(page<0 || page>100000 || q.length()>120) throw invalid("Invalid order filter.");
        Farmer seller=received ? actor.farmer() : null;
        var ids=queries.orderPage(page,received,seller==null ? actor.customer().id : seller.id,q,status,from,until);
        var rows=ids.items().isEmpty() ? List.<OrderView>of() :
                orders.findByIdInOrderByIdDesc(ids.items()).stream().map(o->view(o,seller)).toList();
        return new Results<>(rows,page,10,ids.total());
    }

    MarketQueries.Analytics analytics() { return queries.analytics(actor.farmer().id); }

    List<OrderView> history() {
        return orders.findByCustomerIdOrderByIdDesc(actor.customer().id).stream().map(o -> view(o, null)).toList();
    }

    OrderView detail(UUID id) {
        return view(own(id, actor.customer()), null);
    }

    private Purchase own(UUID id, Customer customer) {
        return orders.findByPublicIdAndCustomerId(id, customer.id).orElseThrow(() -> missing("Order"));
    }

    List<OrderView> received() {
        Farmer farmer = actor.farmer();
        return orders.received(farmer.id).stream().map(o -> view(o, farmer)).toList();
    }

    OrderView cancel(UUID id) {
        Customer customer = actor.customer();
        queries.lockOrder(id);
        Purchase order = own(id, customer);
        List<OrderItem> active = order.items.stream().filter(i -> i.status != Status.CANCELLED).toList();
        if (active.isEmpty()) throw conflict("Order already cancelled.");
        change(order, active, Status.CANCELLED);
        return view(order, null);
    }

    OrderView advance(UUID id, Status status) {
        Farmer seller = actor.farmer();
        queries.lockOrder(id);
        Purchase order = orders.findByPublicId(id).orElseThrow(() -> missing("Order"));
        var portion = order.items.stream().filter(i -> seller.id.equals(i.farmer.id)).toList();
        if (portion.isEmpty()) throw missing("Order");
        change(order, portion, status);
        return view(order, seller);
    }

    private void change(Purchase order, List<OrderItem> items, Status status) {
        for (var item : items) Rules.transition(item.status, status);
        if (status == Status.CANCELLED) {
            var ids = items.stream().map(i -> i.productId).sorted().toList();
            queries.lockProducts(ids);
            var listings = products.findAllByIdInOrderById(ids);
            if (listings.size() != ids.size()) throw conflict("Cannot restore stock.");
            var quantities = items.stream().collect(java.util.stream.Collectors.toMap(i -> i.productId, i -> i.quantity));
            for (Product p : listings) p.restore(quantities.get(p.getId()));
        }
        var now=java.time.Instant.now();
        items.forEach(i -> {
            i.status=status;
            if(status==Status.DELIVERED) i.deliveredAt=now;
        });
        inbox.status(order.id,status.name());
        if(status==Status.CANCELLED) items.stream().map(i->i.farmer.id).distinct().forEach(id->
            inbox.send(id,"Order cancelled · "+order.publicId.toString().substring(0,8),"farmer/orders"));
        order.touch();
    }

    // A farmer receives only their lines, totals and status. No buyer address leaves this boundary.
    private OrderView view(Purchase order, Farmer seller) {
        var lines = order.items.stream().filter(i -> seller == null || seller.id.equals(i.farmer.id))
                .map(OrderItem::view).toList();
        BigDecimal total = seller == null ? order.total
                : lines.stream().map(OrderLine::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal active = lines.stream().filter(i -> i.status() != Status.CANCELLED)
                .map(OrderLine::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new OrderView(order.publicId, order.createdAt, lines, total, active, Rules.overall(lines),
                seller == null ? BasketService.shipping(order.shipping.destination) : null,
                seller==null ? order.coupon : null, lines.stream().map(OrderLine::discount).reduce(BigDecimal.ZERO,BigDecimal::add));
    }
}
