package in.agriconnect.market;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import static in.agriconnect.market.MarketApi.*;
import static in.agriconnect.market.MarketException.*;

/** PostgreSQL operations that need explicit row ordering or aggregate projections. */
@Repository
class MarketQueries {
    private final JdbcClient db;

    MarketQueries(JdbcClient db) { this.db = db; }

    boolean validCrop(String crop) {
        return db.sql("select exists(select 1 from produce_groups where crop=?)").param(crop).query(Boolean.class).single();
    }
    private static final String CATEGORIES = """
        select distinct c.name from products p join categories c on c.id=p.category_id
        join inventory i on i.product_id=p.id
        where p.published and not p.archived and not p.moderated and i.available_qty>0 and p.farmer_id=
        """;
    List<String> families(long id) {
        return db.sql(CATEGORIES+"?").param(id).query(String.class).list();
    }

    record Preview(Storefront farm,List<Long> ids,long total) {}

    List<Preview> directory(int page) {
        return db.sql("""
            select f.*,u.demo,count(*) over() as total,photos.ids,array(%s f.user_id) as categories
            from farmer_profiles f join users u on u.id=f.user_id
            cross join lateral (
              select array(select p.id from products p where p.farmer_id=f.user_id and p.published
                and not p.archived and not p.moderated order by p.created_at desc,p.id desc limit 3) ids
            ) photos
            where f.verified and u.enabled and cardinality(photos.ids)>0
            order by f.farm_name,f.user_id limit 16 offset ?
            """.formatted(CATEGORIES)).param(page*16).query((r,i) -> new Preview(new Storefront(r.getString("slug"),
                r.getString("farm_name"),r.getString("district"),true,r.getBoolean("demo"),
                r.getString("description"),r.getString("city"),r.getString("state"),r.getString("specialties"),
                r.getString("public_name"),r.getBigDecimal("latitude"),r.getBigDecimal("longitude"),
                List.of((String[])r.getArray("categories").getArray())),
                List.of((Long[])r.getArray("ids").getArray()),r.getLong("total"))).list();
    }

    void lockProducts(List<Long> ids) {
        if (ids.isEmpty()) return;
        // Acquire the same locks in the same order before loading any mutable JPA state.
        var locked = db.sql("select id from products where id in (:ids) order by id for update")
                .param("ids", ids).query(Long.class).list();
        if (locked.size() != ids.size()) throw missing("Product");
        db.sql("select product_id from inventory where product_id in (:ids) order by product_id for update")
                .param("ids", ids).query(Long.class).list();
    }

    void lockOrder(UUID id) {
        db.sql("select id from orders where public_id = ? for update").param(id)
                .query(Long.class).optional().orElseThrow(() -> missing("Order"));
    }

    StockSummary inventory(long farmer) {
        return db.sql("""
            select count(*), count(*) filter(where available_qty > 0),
                   count(*) filter(where available_qty > 0 and available_qty <= low_stock_threshold),
                   count(*) filter(where available_qty = 0),
                   count(*) filter(where published and not moderated and f.verified)
            from products p join inventory i on p.id = i.product_id
            join farmer_profiles f on f.user_id = p.farmer_id
            where p.farmer_id = ? and not archived
            """).param(farmer).query((rs, n) -> new StockSummary(rs.getLong(1), rs.getLong(2),
                    rs.getLong(3), rs.getLong(4), rs.getLong(5))).single();
    }

    Sales sales(long farmer) {
        return db.sql("""
            select count(distinct order_id), count(*), coalesce(sum(subtotal-discount), 0.00)
            from order_items where farmer_id = ? and status = 'DELIVERED'
            """).param(farmer).query((rs, n) -> new Sales(rs.getLong(1), rs.getLong(2),
                    rs.getBigDecimal(3))).single();
    }
}
