package in.agriconnect.market;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** HTTP contracts. Prices and customer / seller identities never come from a cart request. */
public final class MarketApi {
    private MarketApi() {}

    public enum Unit { KG, PIECE, BUNCH }
    public enum SortBy { NEWEST, PRICE_ASC, PRICE_DESC, NAME }
    public enum Status { PENDING, CONFIRMED, PREPARING, SHIPPED, DELIVERED, CANCELLED }

    public record Image(
            @NotBlank @Size(max = 160)
            @Pattern(regexp = "[a-zA-Z0-9_-]+(/[a-zA-Z0-9_-]+)*([.](png|jpg|jpeg|webp))?")
            String storageKey,
            @NotBlank @Size(max = 160) String altText) {}

    public record Stock(
            @NotNull @PositiveOrZero @Digits(integer = 9, fraction = 3) BigDecimal availableQty,
            @NotNull @PositiveOrZero @Digits(integer = 9, fraction = 3) BigDecimal lowStockThreshold) {}

    public record Listing(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 1500) String description,
            @NotBlank @Size(max = 64) String category,
            @NotNull @Positive @Digits(integer = 12, fraction = 2) BigDecimal price,
            @NotNull Unit unit,
            @NotNull @PastOrPresent LocalDate harvestDate,
            @NotNull @Size(max = 8) List<@NotNull @Valid Image> images,
            @Size(max=40) String crop, @Size(max=80) String variety, @Size(max=250) String growing,
            @Size(max=250) String storage, @Size(max=120) String expected, @Size(max=60) String batch,
            @Valid Stock initialStock) {}

    public record ProductView(long id, String name, String description, String category, String farmer,
            BigDecimal price, Unit unit, LocalDate harvestDate, BigDecimal availableQty,
            boolean available, boolean archived, boolean published, boolean moderated, List<Image> images, long reviewCount, BigDecimal averageRating, BigDecimal lowStockThreshold, Instant createdAt, Instant updatedAt,
            String crop,String variety,String growing,String storage,String expected,String batch) {}

    public record Search(@Size(max = 120) String q, @Size(max = 64) String category,
            @Size(max = 64) String farmer,
            @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal minPrice,
            @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal maxPrice,
            Boolean available, SortBy sort, @Min(0) @Max(100000) Integer page,
            @Min(1) @Max(50) Integer size) {}

    public record Results<T>(List<T> items, int page, int size, long total) {}
    public record Quantity(@NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal quantity) {}
    public record CartListing(String name, String farmer, String category, BigDecimal availableQty,
                              boolean available, List<Image> images) {}
    public record CartLine(long productId, String name, Unit unit, BigDecimal quantity,
                           BigDecimal price, BigDecimal subtotal, boolean purchasable, CartListing listing) {}
    public record Cart(List<CartLine> items, BigDecimal total) {}
    public record Shipping(String recipient, String line1, String city, String state, String pin) {}
    public record AddressView(long id, Shipping address, boolean primary) {}
    public record Checkout(@NotNull @Positive Long addressId, @NotNull UUID idempotencyKey, @Pattern(regexp="[A-Z0-9_-]{3,24}") String coupon) {}
    public record Transition(@NotNull Status status) {}
    public record OrderLine(long productId, String farmer, String name, Unit unit, BigDecimal quantity,
                            BigDecimal price, BigDecimal subtotal, BigDecimal discount, Status status, Instant deliveredAt) {}
    public record OrderView(UUID id, Instant createdAt, List<OrderLine> items, BigDecimal total,
                            BigDecimal activeTotal, Status status, Shipping delivery, String coupon, BigDecimal discount) {}
    public record Storefront(String slug, String farmName, String district, boolean verified, boolean demo,
            String description, String city, String state, String specialties, String publicName,
            java.math.BigDecimal latitude, java.math.BigDecimal longitude, List<String> categories) {}
    public record StockLine(long productId, String name, Unit unit, BigDecimal availableQty,
                            BigDecimal lowStockThreshold) {}
    public record StockSummary(long listings, long inStock, long lowStock, long outOfStock, long active) {}
    public record Sales(long deliveredOrders, long deliveredLines, BigDecimal revenue) {}
}
