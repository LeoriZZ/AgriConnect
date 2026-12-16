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
                   count(*) filter(where available_qty = 0)
            from products p join inventory i on p.id = i.product_id
            where farmer_id = ? and not archived
            """).param(farmer).query((rs, n) -> new StockSummary(rs.getLong(1), rs.getLong(2),
                    rs.getLong(3), rs.getLong(4))).single();
    }

    Sales sales(long farmer) {
        return db.sql("""
            select count(distinct order_id), count(*), coalesce(sum(subtotal), 0.00)
            from order_items where farmer_id = ? and status = 'DELIVERED'
            """).param(farmer).query((rs, n) -> new Sales(rs.getLong(1), rs.getLong(2),
                    rs.getBigDecimal(3))).single();
    }
}
