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

    // Project only public fields. Fetch reviews and ordered galleries in the same round trip.
    java.util.Map<Long,ProductView> cards(List<Long> ids) {
        if(ids.isEmpty()) return java.util.Map.of();
        var actor=in.agriconnect.security.Identity.current();
        var rows=db.sql("""
            select p.*,c.slug as category,f.slug as farm,i.available_qty,i.low_stock_threshold,
                ratings.n,ratings.rating,
                array(select storage_key from product_images where product_id=p.id order by position) as keys,
                array(select alt_text from product_images where product_id=p.id order by position) as alts
            from products p join inventory i on i.product_id=p.id join categories c on c.id=p.category_id
            join farmer_profiles f on f.user_id=p.farmer_id join users u on u.id=f.user_id
            cross join lateral (select count(*) as n,round(avg(rating),1) as rating from product_reviews
                              where product_id=p.id and not hidden) ratings
            where p.id in (:ids) and p.published and not p.archived and not p.moderated and f.verified and u.enabled
            """).param("ids",ids).query((r,n)->{
                String[] keys=(String[])r.getArray("keys").getArray(),alts=(String[])r.getArray("alts").getArray();
                var photos=new java.util.ArrayList<Image>();
                for(int i=0;i<keys.length;i++) photos.add(new Image(keys[i],alts[i]));
                var qty=r.getBigDecimal("available_qty");
                return new ProductView(r.getLong("id"),r.getString("name"),r.getString("description"),
                    r.getString("category"),r.getString("farm"),r.getBigDecimal("price"),Unit.valueOf(r.getString("unit")),
                    r.getObject("harvest_date",java.time.LocalDate.class),qty,qty.signum()>0,false,true,false,photos,
                    r.getLong("n"),r.getBigDecimal("rating"),
                    actor!=null && actor.id()==r.getLong("farmer_id") ? r.getBigDecimal("low_stock_threshold") : null,
                    r.getTimestamp("created_at").toInstant(),r.getTimestamp("updated_at").toInstant(),
                    r.getString("crop"),r.getString("variety"),r.getString("growing"),r.getString("storage"),
                    r.getString("expected"),r.getString("batch"));
            }).list();
        return rows.stream().collect(java.util.stream.Collectors.toMap(ProductView::id,p->p));
    }

    Results<ProductView> latest(int page,int size,boolean available) {
        String eligible="""
             from products p join farmer_profiles f on f.user_id=p.farmer_id join users u on u.id=f.user_id
             join inventory i on i.product_id=p.id where f.verified and u.enabled and p.published
             and not p.archived and not p.moderated
            """+(available?" and i.available_qty>0":"");
        var ids=db.sql("select p.id"+eligible+" order by p.created_at desc,p.id desc limit ? offset ?")
                .params(size,page*size).query(Long.class).list();
        var found=cards(ids);
        long total=db.sql("select count(*)"+eligible).query(Long.class).single();
        return new Results<>(ids.stream().map(found::get).filter(java.util.Objects::nonNull).toList(),page,size,total);
    }

    record Preview(Storefront farm,List<Long> ids,long total) {}

    List<Preview> directory(int page,List<String> slugs,boolean options) {
        return db.sql("""
            select f.*,u.demo,count(*) over() as total,photos.ids,array(%s f.user_id) as categories
            from farmer_profiles f join users u on u.id=f.user_id
            cross join lateral (
              select array(select p.id from products p where p.farmer_id=f.user_id and p.published
                and not p.archived and not p.moderated order by p.created_at desc,p.id desc limit 3) ids
            ) photos
            where f.verified and u.enabled and cardinality(photos.ids)>0
            and (:all or f.slug in (:slugs))
            order by f.farm_name,f.user_id limit :size offset :offset
            """.formatted(CATEGORIES)).param("all",slugs.isEmpty()).param("slugs",slugs.isEmpty()?List.of(""):slugs)
                .param("size",options?Integer.MAX_VALUE:16).param("offset",page*16).query((r,i) -> new Preview(new Storefront(r.getString("slug"),
                r.getString("farm_name"),r.getString("district"),true,r.getBoolean("demo"),
                r.getString("description"),r.getString("city"),r.getString("state"),r.getString("specialties"),
                r.getString("public_name"),r.getBigDecimal("latitude"),r.getBigDecimal("longitude"),
                List.of((String[])r.getArray("categories").getArray())),
                List.of((Long[])r.getArray("ids").getArray()),r.getLong("total"))).list();
    }

    Results<Long> orderPage(int page,boolean seller,long owner,String q,String status,String from,String until) {
        java.time.LocalDate start,end;
        try {
            start=java.time.LocalDate.parse(from.isEmpty()?"0001-01-01":from);
            end=java.time.LocalDate.parse(until.isEmpty()?"9999-12-31":until);
            if(!status.isEmpty()) Status.valueOf(status);
        } catch(java.time.DateTimeException | IllegalArgumentException e) { throw invalid("Invalid order filter."); }
        if(start.isAfter(end)) throw invalid("Invalid date range.");
        String sql=seller ? """
            select o.id from order_items i join orders o on o.id=i.order_id where i.farmer_id=:owner
              and (o.created_at at time zone 'Asia/Kolkata')::date between :start and :end
            group by o.id
            having (position(lower(:q) in o.public_id::text)>0 or bool_or(position(lower(:q) in lower(i.name))>0))
              and (:status='' or min(i.status)=:status and max(i.status)=:status)
            """ : "select id from orders where customer_id=:owner";
        var params=new java.util.HashMap<String,Object>();
        params.put("owner",owner);
        if(seller) {
            params.put("q",q.replaceFirst("^#",""));
            params.put("status",status);
            params.put("start",start);
            params.put("end",end);
        }
        var count=db.sql("select count(*) from ("+sql+") matches").params(params).query(Long.class).single();
        var ids=db.sql(sql+" order by id desc limit 10 offset :offset").params(params)
                .param("offset",page*10).query(Long.class).list();
        return new Results<>(ids,page,10,count);
    }

    record Bucket(String day,String status,long orders,java.math.BigDecimal revenue) {}
    record Top(long id,String name,long lines,java.math.BigDecimal amount) {}
    record Analytics(long orders,long pending,List<Bucket> buckets,List<Top> top) {}

    Analytics analytics(long farmer) {
        // A seller advances all their lines together. Undated historical deliveries stay in lifetime totals.
        var buckets=db.sql("""
            with portions as (
              select o.id,i.status,sum(i.subtotal-i.discount) as value,
                (case when i.status='DELIVERED' then max(i.delivered_at) else o.created_at end
                    at time zone 'Asia/Kolkata')::date as day
              from orders o join order_items i on i.order_id=o.id where i.farmer_id=? group by o.id,i.status
            )
            select day::text,status,count(*) as orders,sum(value) as revenue from portions
              where day>=date_trunc('month',now() at time zone 'Asia/Kolkata')-interval '5 months'
              group by day,status order by day
            """).param(farmer).query(Bucket.class).list();
        var top=db.sql("""
            select product_id as id,(array_agg(name order by id desc))[1] as name,count(*) as lines,
                sum(subtotal-discount) as amount from order_items where farmer_id=? and status='DELIVERED'
            group by product_id order by amount desc,product_id limit 5
            """).param(farmer).query(Top.class).list();
        return db.sql("""
            select count(distinct order_id),count(distinct order_id) filter(where status='PENDING')
            from order_items where farmer_id=?
            """).param(farmer).query((r,i)->new Analytics(r.getLong(1),r.getLong(2),buckets,top)).single();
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
