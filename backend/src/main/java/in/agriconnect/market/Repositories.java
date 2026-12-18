package in.agriconnect.market;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.Repository;

interface Customers extends Repository<Customer, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Customer c where c.id = :id and c.user.enabled and not c.user.demo")
    Optional<Customer> lockById(long id);
}

interface Farmers extends Repository<Farmer, Long> {
    @EntityGraph(attributePaths = "user")
    @Query("""
        select f from Farmer f where f.verificationStatus=:status and not f.user.demo
        and locate(lower(:q),lower(concat(f.farmName,' ',f.user.fullName,' ',coalesce(f.city,''),' ',f.district)))>0
        order by f.id
        """)
    org.springframework.data.domain.Page<Farmer> applications(String q,
            String status, org.springframework.data.domain.Pageable pageable);
    @EntityGraph(attributePaths = "user")
    Optional<Farmer> findBySlugAndVerifiedTrueAndUserEnabledTrue(String slug);
    @EntityGraph(attributePaths = "user")
    Optional<Farmer> findByIdAndUserEnabledTrue(long id);
}

interface Addresses extends JpaRepository<Address, Long> {
    List<Address> findByOwnerIdAndDeletedFalseOrderById(Long id);
    Optional<Address> findByIdAndOwnerIdAndDeletedFalse(Long id, Long ownerId);
}

interface Products extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    @EntityGraph(attributePaths = {"category", "farmer.user", "inventory"})
    Optional<Product> findDetailedByIdAndArchivedFalse(Long id);

    @EntityGraph(attributePaths = {"category", "farmer.user", "inventory"})
    List<Product> findAllByIdInOrderById(List<Long> ids);

    @EntityGraph(attributePaths = {"category", "farmer.user", "inventory"})
    org.springframework.data.domain.Page<Product> findAll(
        org.springframework.data.jpa.domain.Specification<Product> spec, org.springframework.data.domain.Pageable pageable);

    @Query("""
        select p from Product p join fetch p.inventory i
        where p.farmer.id = :farmer and not p.archived
        and i.availableQty <= i.lowStockThreshold order by i.availableQty, p.id
        """)
    List<Product> low(long farmer);
}

interface Carts extends JpaRepository<CartItem, Long> {
    Optional<CartItem> findByCustomerIdAndProductId(long customer, long product);

    @Query("""
        select c from CartItem c join fetch c.product p join fetch p.inventory join fetch p.category join fetch p.farmer f join fetch f.user
        where c.customer.id = :customer order by p.id
        """)
    List<CartItem> lines(long customer);

    @Query("select c.product.id from CartItem c where c.customer.id = :customer order by c.product.id")
    List<Long> productIds(long customer);

    @Modifying
    @Query("delete from CartItem c where c.customer.id = :customer")
    void clear(long customer);
}

interface Wishes extends JpaRepository<WishlistItem, Long> {
    Optional<WishlistItem> findByCustomerIdAndProductId(long customer, long product);
    @Query("""
        select p from WishlistItem w join w.product p join fetch p.inventory
        join fetch p.category join fetch p.farmer f join fetch f.user where w.customer.id = :customer order by w.id desc
        """)
    List<Product> saved(long customer,org.springframework.data.domain.Pageable page);
    long countByCustomerId(long customer);
    @Query("select w.product.id from WishlistItem w where w.customer.id=:customer")
    List<Long> ids(long customer);
}

interface Orders extends JpaRepository<Purchase, Long> {
    @EntityGraph(attributePaths = {"shipping", "items.farmer"})
    List<Purchase> findByIdInOrderByIdDesc(List<Long> ids);

    @EntityGraph(attributePaths = {"shipping", "items.farmer"})
    Optional<Purchase> findByCustomerIdAndIdempotencyKey(long customer, UUID key);

    @EntityGraph(attributePaths = {"shipping", "items.farmer"})
    Optional<Purchase> findByPublicIdAndCustomerId(UUID id, long customer);

    @EntityGraph(attributePaths = {"shipping", "items.farmer"})
    List<Purchase> findByCustomerIdOrderByIdDesc(long customer);

    @Query("""
        select distinct o from Purchase o join fetch o.items i join fetch i.farmer join fetch o.shipping
        where i.farmer.id = :farmer order by o.id desc
        """)
    List<Purchase> received(long farmer);

    @EntityGraph(attributePaths = {"shipping", "items.farmer"})
    Optional<Purchase> findByPublicId(UUID id);
}
