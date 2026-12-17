package in.agriconnect.market;

import in.agriconnect.security.Identity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import static in.agriconnect.market.MarketException.*;

@RestController
@RequestMapping("/api/v1")
@Transactional
public class ReviewController {
    private final JdbcClient db;
    private final CatalogService catalog;
    private final CurrentActor actor;
    private final AdminRepository admin;

    ReviewController(JdbcClient db, CatalogService catalog, CurrentActor actor, AdminRepository admin) {
        this.db = db;
        this.catalog = catalog;
        this.actor = actor;
        this.admin = admin;
    }

    public record Input(@Min(1) @Max(5) int rating, @NotBlank @Size(max=1200) String message) {}
    public record Comment(long id, String product, int rating, String message, Instant updatedAt, boolean hidden) {}
    public record ThreadView(List<Comment> items, boolean eligible, Comment mine, long reviewCount, java.math.BigDecimal averageRating) {}
    private static final String SELECT = """
        select r.id,p.name as product,r.rating,r.message,r.updated_at,r.hidden
        from product_reviews r join products p on p.id=r.product_id
        """;

    private boolean delivered(long customer, long product) {
        return db.sql("""
            select exists(select 1 from orders o join order_items i on i.order_id=o.id
                where o.customer_id=? and i.product_id=? and i.farmer_id<>? and i.status='DELIVERED')
            """).params(customer,product,customer).query(Boolean.class).single();
    }

    @GetMapping("/products/{id}/reviews")
    public ThreadView read(@PathVariable long id, @RequestParam(defaultValue="0") int page) {
        var product = catalog.detail(id);
        if (page < 0 || page > 100000) throw invalid("Invalid page.");
        var items = db.sql(SELECT + "where r.product_id=? and not r.hidden order by r.id desc limit 10 offset ?")
                .params(id,page*10).query(Comment.class).list();
        var user = Identity.current();
        if (user == null || !"CUSTOMER".equals(user.role())) return new ThreadView(items,false,null,product.reviewCount(),product.averageRating());
        var mine = db.sql(SELECT + "where r.product_id=? and r.customer_id=?")
                .params(id,user.id()).query(Comment.class).optional().orElse(null);
        return new ThreadView(items,delivered(user.id(),id),mine,product.reviewCount(),product.averageRating());
    }

    @PostMapping("/me/reviews/{id}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void create(@PathVariable long id, @Valid @RequestBody Input input) {
        long customer = actor.customer().id;
        catalog.detail(id);
        if (!delivered(customer,id)) throw forbidden();
        int added = db.sql("""
            insert into product_reviews(customer_id,product_id,rating,message)
            values(?,?,?,?) on conflict do nothing
            """).params(customer,id,input.rating(),input.message().strip()).update();
        if (added == 0) throw conflict("You already reviewed this product. Edit your review instead.");
    }

    @PutMapping("/me/reviews/{id}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void edit(@PathVariable long id, @Valid @RequestBody Input input) {
        long customer = actor.customer().id;
        if (!delivered(customer,id)) throw forbidden();
        int changed = db.sql("""
            update product_reviews set rating=?,message=?,updated_at=now()
            where customer_id=? and product_id=? and not hidden
            """).params(input.rating(),input.message().strip(),customer,id).update();
        if (changed == 0) throw missing("Editable review");
    }

    @DeleteMapping("/me/reviews/{id}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        if (db.sql("delete from product_reviews where product_id=? and customer_id=?")
                .params(id,actor.customer().id).update()==0) throw missing("Review");
    }

    @GetMapping("/admin/reviews")
    public MarketApi.Results<Comment> queue(@RequestParam(defaultValue="0") int page) {
        if (page < 0 || page > 100000) throw invalid("Invalid page.");
        var rows = db.sql(SELECT + "order by r.updated_at desc,r.id desc limit 10 offset ?")
                .param(page*10).query(Comment.class).list();
        return new MarketApi.Results<>(rows,page,10,db.sql("select count(*) from product_reviews").query(Long.class).single());
    }

    @PutMapping("/admin/reviews/{id}/moderation")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void moderate(@PathVariable long id, @Valid @RequestBody AccountApi.Moderation input) {
        if (db.sql("update product_reviews set hidden=? where id=? and hidden<>?")
                .params(input.hidden(),id,input.hidden()).update()==0) throw conflict("Review missing or already updated.");
        admin.audit(input.hidden() ? "HIDE" : "RESTORE","REVIEW",id,input.reason());
    }
}
