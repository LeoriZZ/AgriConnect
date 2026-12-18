package in.agriconnect.market;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;
import static in.agriconnect.market.MarketApi.*;

@Entity
@Table(name = "orders")
class Purchase extends RecordTime {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    UUID publicId;
    UUID idempotencyKey;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    Customer customer;
    @ManyToOne(fetch = FetchType.LAZY)
    Address address;
    BigDecimal total;
    String coupon;
    BigDecimal discount=BigDecimal.ZERO;
    @OneToOne(mappedBy = "order", cascade = CascadeType.ALL, optional = false, fetch = FetchType.LAZY)
    OrderAddress shipping;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    @OrderBy("id") @BatchSize(size = 50)
    List<OrderItem> items = new ArrayList<>();
}

@Entity
@Table(name = "order_addresses")
class OrderAddress extends RecordTime {
    @Id @Column(name = "order_id")
    Long id;
    @OneToOne(fetch = FetchType.LAZY) @MapsId @JoinColumn(name = "order_id")
    Purchase order;
    @Embedded Destination destination;
}

@Entity
@Table(name = "order_items")
class OrderItem extends RecordTime {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    Purchase order;
    @ManyToOne(fetch = FetchType.LAZY)
    Product product;
    @Column(name = "product_id", insertable = false, updatable = false)
    Long productId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "farmer_id")
    Farmer farmer;
    String name;
    @Enumerated(EnumType.STRING)
    Unit unit;
    BigDecimal quantity;
    BigDecimal price;
    BigDecimal subtotal;
    BigDecimal discount=BigDecimal.ZERO;
    @Enumerated(EnumType.STRING)
    Status status;
    java.time.Instant deliveredAt;

    OrderLine view() {
        return new OrderLine(productId, farmer.slug, name, unit, quantity, price, subtotal.subtract(discount), discount, status, deliveredAt);
    }
}
