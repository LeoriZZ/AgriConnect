package in.agriconnect.market;

import in.agriconnect.security.Identity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import static in.agriconnect.market.AccountApi.*;
import static in.agriconnect.market.MarketApi.Results;
import static in.agriconnect.market.MarketException.*;

@Repository
class AdminRepository {
    private final JdbcClient db;
    AdminRepository(JdbcClient db) { this.db = db; }

    Results<UserView> users(String query, Role role, Status status, int page, int size) {
        String where = """
                 from users where not demo
                 and (position(lower(:q) in lower(email))>0 or position(lower(:q) in lower(full_name))>0)
                 and (:role='' or role=:role)
                 and (:status='' or enabled=(:status='ACTIVE'))
                """;
        var params = java.util.Map.of("q",query,"role",role == null ? "" : role.name(),
                "status",status == null ? "" : status.name());
        long total = db.sql("select count(*)" + where).params(params).query(Long.class).single();
        var users = db.sql("""
                select id,full_name,email,phone,role,
                    case when enabled then 'ACTIVE' else 'SUSPENDED' end as status,created_at,email_verified_at is not null as email_verified
                """ + where + " order by id limit :size offset :start").params(params)
                .param("size",size).param("start",page*size).query(UserView.class).list();
        return new Results<>(users,page,size,total);
    }

    void state(long id, boolean active) {
        int changed = db.sql("""
                update users set enabled=?,auth_version=auth_version+1
                where id=? and not demo and role<>'ADMIN' and enabled<>?
                """).params(active,id,active).update();
        if (changed == 0) throw conflict("Account cannot be changed or is already in this state.");
    }

    void audit(String action, String target, long id, String reason) {
        db.sql("insert into admin_audit(actor_id,action,target_type,target_id,reason) values(?,?,?,?,?)")
                .params(Identity.current().id(),action,target,id,reason.strip()).update();
    }

    Metrics metrics() {
        return db.sql("""
                select (select count(*) from users where not demo) as accounts,
                    (select count(*) from farmer_profiles where verification_status='PENDING') as pending_farms,
                    (select count(*) from products where not archived) as listings,
                    (select count(*) from orders) as orders,
                    (select coalesce(sum(subtotal-discount),0) from order_items where status='DELIVERED') as delivered_value,
                    (select count(*) from product_reviews where not hidden) as published_reviews,
                    (select count(*) from products where moderated and not archived) as hidden_listings,
                    (select count(*) from bulk_requests where status='ACCEPTED') as agreements,
                    (select count(*) from orders where coupon is not null) as redemptions,
                    (select count(*) from produce_groups where cardinality(months)>0) as seasonal_crops
                """).query(Metrics.class).single();
    }
}
