package in.agriconnect.market;

import in.agriconnect.security.Identity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import static in.agriconnect.market.MarketException.*;

@RestController
@RequestMapping("/api/v1")
@Transactional
public class BulkController {
    private final JdbcClient db;
    private final CatalogService catalog;
    private final Inbox inbox;
    BulkController(JdbcClient db,CatalogService catalog,Inbox inbox) {
        this.db=db;
        this.catalog=catalog;
        this.inbox=inbox;
    }

    public record Inquiry(@Positive long productId,@NotNull @DecimalMin(value="1",inclusive=false)
        @Digits(integer=9,fraction=3) BigDecimal quantity,@NotNull LocalDate needed,
        @Size(max=500) String requirements,@NotNull UUID requestKey) {}
    public record Quote(@NotNull @Positive @Digits(integer=9,fraction=3) BigDecimal offered,
        @NotNull @Positive @Digits(integer=12,fraction=2) BigDecimal price,
        @NotNull LocalDate availableOn,@NotNull LocalDate validUntil,@Size(max=500) String notes) {}
    public record Deal(long id,long productId,String name,String unit,String farm,BigDecimal quantity,
        LocalDate needed,String requirements,String status,Quote quote) {}
    public enum Action { ACCEPT, REJECT, CANCEL, WITHDRAW }

    static LocalDate today() { return LocalDate.now(ZoneId.of("Asia/Kolkata")); }
    private static final String SELECT="""
        select b.*,p.farmer_id,f.farm_name,q.offered,q.price,q.available_on,q.valid_until,q.notes
        from bulk_requests b join products p on p.id=b.product_id
        join farmer_profiles f on f.user_id=p.farmer_id left join quotations q on q.request_id=b.id
        where
        """;
    // Expiry is calculated on each read and decision, even if no background process ran.
    private String status(java.sql.ResultSet r) throws java.sql.SQLException {
        String state=r.getString("status");
        if (state.equals("REQUESTED") && today().isAfter(r.getObject("needed",LocalDate.class))
            || state.equals("QUOTED") && today().isAfter(r.getObject("valid_until",LocalDate.class))) return "EXPIRED";
        return state;
    }
    private boolean seller() { return Identity.current().role().equals("FARMER"); }
    private String ownership() { return seller() ? " p.farmer_id=? " : " b.customer_id=? "; }

    @GetMapping("/me/bulk")
    public List<Deal> list(@RequestParam(defaultValue="0") int page) {
        if(page<0 || page>100000) throw invalid("Invalid page.");
        return db.sql(SELECT+ownership()+"order by b.id desc limit 10 offset ?")
          .params(Identity.current().id(),page*10).query((r,i)->new Deal(r.getLong("id"),r.getLong("product_id"),
            r.getString("name"),r.getString("unit"),r.getString("farm_name"),r.getBigDecimal("quantity"),
            r.getObject("needed",LocalDate.class),r.getString("requirements"),status(r),
            r.getBigDecimal("offered")==null?null:new Quote(r.getBigDecimal("offered"),r.getBigDecimal("price"),
              r.getObject("available_on",LocalDate.class),r.getObject("valid_until",LocalDate.class),r.getString("notes")))).list();
    }

    @PostMapping("/me/bulk")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void request(@Valid @RequestBody Inquiry input) {
        if(seller()) throw forbidden();
        var p=catalog.detail(input.productId());
        Rules.measurement(p.unit(),input.quantity());
        if(input.needed().isBefore(today())) throw invalid("Select today or later.");
        int created=db.sql("""
            insert into bulk_requests(customer_id,product_id,name,unit,quantity,needed,requirements,request_key)
            values(?,?,?,?,?,?,?,?) on conflict do nothing
            """).params(Identity.current().id(),p.id(),p.name(),p.unit().name(),input.quantity(),
                input.needed(),input.requirements(),input.requestKey()).update();
        if(created==1) inbox.send(db.sql("select farmer_id from products where id=?").param(p.id()).query(Long.class).single(),
            "Bulk request · "+p.name(),"farmer/bulk");
    }

    private record Locked(long product,long recipient,String unit,String name,String status,LocalDate needed) {}
    private Locked lock(long id) {
        return db.sql(SELECT+ownership()+"and b.id=? for update of b").params(Identity.current().id(),id)
          .query((r,i)->new Locked(r.getLong("product_id"),r.getLong(seller()?"customer_id":"farmer_id"),
             r.getString("unit"),r.getString("name"),status(r),r.getObject("needed",LocalDate.class)))
          .optional().orElseThrow(()->missing("Request"));
    }
    private void update(long id,Locked row,String state) {
        db.sql("update bulk_requests set status=? where id=?").params(state,id).update();
        inbox.send(row.recipient(),row.name()+" · "+state,seller()?"account/bulk":"farmer/bulk");
    }

    @PutMapping("/me/bulk/{id}/quote")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void quote(@PathVariable long id,@RequestBody @Valid Quote input) {
        if(!seller()) throw forbidden();
        var row=lock(id);
        if(!row.status().equals("REQUESTED")) throw conflict("This request is no longer open.");
        catalog.detail(row.product());
        Rules.measurement(MarketApi.Unit.valueOf(row.unit()),input.offered());
        Rules.subtotal(input.price(),input.offered());
        if(input.validUntil().isBefore(today()) || input.validUntil().isAfter(input.availableOn())
            || input.availableOn().isAfter(row.needed())) throw invalid("Validity must end between today and availability. Supply by the requested date.");
        db.sql("insert into quotations values(?,?,?,?,?,?)")
            .params(id,input.offered(),input.price(),input.availableOn(),input.validUntil(),input.notes()).update();
        update(id,row,"QUOTED");
    }

    @PutMapping("/me/bulk/{id}/decision/{action}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void decide(@PathVariable long id,@PathVariable Action action) {
        var row=lock(id);
        if(seller()!=(action==Action.WITHDRAW)) throw forbidden();
        if(action==Action.CANCEL && row.status().equals("REQUESTED")) update(id,row,"CANCELLED");
        else if(row.status().equals("QUOTED") && action!=Action.CANCEL) {
            if(action==Action.ACCEPT) catalog.detail(row.product());
            update(id,row,action==Action.ACCEPT?"ACCEPTED":action==Action.REJECT?"REJECTED":"CANCELLED");
        } else throw conflict("This action is no longer available.");
    }
}
