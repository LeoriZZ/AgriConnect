package in.agriconnect.market;

import in.agriconnect.catalog.entity.Category;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.BatchSize;
import static in.agriconnect.market.MarketApi.*;

@Entity
@Table(name = "products")
class Product extends RecordTime {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "farmer_id")
    Farmer farmer;
    @ManyToOne(fetch = FetchType.LAZY)
    Category category;
    String name;
    String description;
    String crop, variety, growing, storage, expected, batch;
    BigDecimal price;
    @Enumerated(EnumType.STRING)
    Unit unit;
    LocalDate harvestDate;
    boolean archived;
    boolean published;
    boolean moderated;
    @org.hibernate.annotations.Formula("(select count(*) from product_reviews r where r.product_id=id and not r.hidden)")
    long reviewCount;
    @org.hibernate.annotations.Formula("(select round(avg(r.rating),1) from product_reviews r where r.product_id=id and not r.hidden)")
    BigDecimal averageRating;

    boolean visible() {
        return !archived && published && !moderated && farmer.verified && farmer.user.active();
    }

    @OneToOne(mappedBy = "product", cascade = CascadeType.ALL, optional = false)
    Inventory inventory;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    @BatchSize(size = 50)
    List<ProductImage> images = new ArrayList<>();

    boolean available() {
        return visible() && inventory.availableQty.signum() > 0;
    }

    // A product reached through a historical order may be a lazy reference.
    // Calling a domain method lets Hibernate initialize it before accessing fields.
    Long getId() { return id; }

    void restore(BigDecimal quantity) {
        var restored = inventory.availableQty.add(quantity);
        if (restored.compareTo(new BigDecimal("999999999.999")) > 0) {
            throw MarketException.conflict("Stock limit exceeded.");
        }
        inventory.availableQty = restored;
        touch();
    }

    private boolean isOwner() {
        var user = in.agriconnect.security.Identity.current();
        return user != null && farmer.id.equals(user.id());
    }

    ProductView view() {
        var photos = images.stream().map(i -> new Image(i.storageKey, i.altText)).toList();
        return new ProductView(id, name, description, category.getSlug(), farmer.slug, price,
                unit, harvestDate, inventory.availableQty, available(), archived, published, moderated, photos, reviewCount, averageRating,
                isOwner() ? inventory.lowStockThreshold : null,
                createdAt, updatedAt, crop,variety,growing,storage,expected,batch);
    }
}

@Entity
@Table(name = "inventory")
class Inventory extends RecordTime {
    @Id @Column(name = "product_id")
    Long id;
    @MapsId @OneToOne(fetch = FetchType.LAZY) @JoinColumn(name = "product_id")
    Product product;
    BigDecimal availableQty;
    BigDecimal lowStockThreshold;
}

@Entity
@Table(name = "product_images")
class ProductImage extends RecordTime {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    Product product;
    String storageKey;
    String altText;
    int position;
}
