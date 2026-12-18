package in.agriconnect.market;

import java.util.*;
import java.math.*;
import java.time.LocalDate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import in.agriconnect.security.Identity;
import static in.agriconnect.market.PromotionController.*;
import static in.agriconnect.market.MarketException.*;

@Service
class Promotions {
    private final JdbcClient db;
    private final Carts carts;
    private final CurrentActor actor;
    Promotions(JdbcClient db,Carts carts,CurrentActor actor) {
        this.db=db;
        this.carts=carts;
        this.actor=actor;
    }

    // A null owner denotes a marketplace campaign. Only an administrator can create one.
    private Long owner() {
        return Identity.current().role().equals("ADMIN") ? null : actor.farmer().id;
    }
    private static final String SELECT="""
        select p.*,(select count(*) from orders where coupon=p.code) as used from promotions p where
        """;
    private static final org.springframework.jdbc.core.RowMapper<Promotion> MAPPER=(r,i)->new Promotion(
        new Input(r.getString("code"),Kind.valueOf(r.getString("kind")),r.getBigDecimal("amount"),
            r.getBigDecimal("minimum"),r.getBigDecimal("cap"),r.getObject("starts",LocalDate.class),
            r.getObject("ends",LocalDate.class),r.getInt("quota")),r.getBoolean("active"),r.getLong("used"));

    List<Promotion> mine() {
        return db.sql(SELECT+" farmer_id is not distinct from ? order by ends desc,code")
            .param(owner()).query(MAPPER).list();
    }

    void create(Input p) {
        if(p.starts().isAfter(p.ends()) || p.kind()==Kind.PERCENT && p.amount().compareTo(BigDecimal.valueOf(100))>0)
            throw invalid("Check the dates and percentage.");
        if(db.sql("insert into promotions(code,farmer_id,kind,amount,minimum,cap,starts,ends,quota) values(?,?,?,?,?,?,?,?,?) on conflict do nothing")
            .params(p.code(),owner(),p.kind().name(),p.amount(),p.minimum(),p.cap(),p.starts(),p.ends(),p.quota())
            .update()==0) throw conflict("Code already in use.");
    }

    void toggle(String code,boolean active) {
        if(db.sql("update promotions set active=? where code=? and farmer_id is not distinct from ?")
            .params(active,code,owner()).update()==0) throw missing("Promotion");
    }

    Savings preview(String code) {
        Purchase draft=new Purchase();
        draft.total=BigDecimal.ZERO;
        for(var line:carts.lines(actor.customer().id)) {
            Rules.checkPurchase(line.product,line.quantity);
            var item=new OrderItem();
            item.farmer=line.product.farmer;
            item.subtotal=Rules.subtotal(line.product.price,line.quantity);
            draft.items.add(item);
            draft.total=Rules.checkAmount(draft.total.add(item.subtotal));
        }
        apply(draft,code);
        return new Savings(draft.discount,draft.total);
    }

    void apply(Purchase order,String code) {
        if(code==null) return;
        // Lock first, then count in a new READ COMMITTED statement after any competing order commits.
        long farm=db.sql("select coalesce(farmer_id,0) from promotions where code=? for update")
            .param(code).query(Long.class).optional().orElseThrow(()->invalid("Unknown discount code."));
        var promo=db.sql(SELECT+" code=?").param(code).query(MAPPER).single();
        Input p=promo.terms();
        var now=BulkController.today();
        if(!promo.active() || now.isBefore(p.starts()) || now.isAfter(p.ends()) || promo.used()>=p.quota())
            throw conflict("This code is inactive, expired or fully redeemed.");
        var eligible=order.items.stream().filter(i->farm==0 || i.farmer.id==farm).toList();
        var base=eligible.stream().map(i->i.subtotal).reduce(BigDecimal.ZERO,BigDecimal::add);
        if(base.signum()==0 || base.compareTo(p.minimum())<0) throw conflict("Eligible items do not meet this offer’s minimum.");
        var value=p.kind()==Kind.FIXED ? p.amount() : base.multiply(p.amount()).movePointLeft(2).setScale(2,RoundingMode.HALF_UP);
        order.discount=value.min(base).min(p.cap()==null?base:p.cap());
        if(order.discount.signum()==0) throw invalid("Discount is below one paisa.");
        order.coupon=code;
        order.total=order.total.subtract(order.discount);
        // Allocate proportionally over the remaining balance so the last line absorbs rounding.
        BigDecimal remaining=order.discount;
        for(var i:eligible) {
            i.discount=remaining.multiply(i.subtotal).divide(base,2,RoundingMode.HALF_UP);
            remaining=remaining.subtract(i.discount);
            base=base.subtract(i.subtotal);
        }
    }
}
