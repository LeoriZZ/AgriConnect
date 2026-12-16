package in.agriconnect.market;

import jakarta.persistence.*;
import java.math.BigDecimal;

@MappedSuperclass
abstract class Selection extends RecordTime {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    Customer customer;
    @ManyToOne(fetch = FetchType.LAZY)
    Product product;
}

@Entity
@Table(name = "cart_items")
class CartItem extends Selection {
    BigDecimal quantity;
}

@Entity
@Table(name = "wishlist_items")
class WishlistItem extends Selection {}
