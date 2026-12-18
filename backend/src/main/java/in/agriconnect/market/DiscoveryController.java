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
public class DiscoveryController {
    private final JdbcClient db;
    private final CatalogService catalog;
    private final Products products;
    private final CurrentActor actor;

    DiscoveryController(JdbcClient db,CatalogService catalog,Products products,CurrentActor actor) {
        this.db=db;
        this.catalog=catalog;
        this.products=products;
        this.actor=actor;
    }

    public record Season(String crop,String label,String family,List<Integer> months,String source) {}
    public record Guidance(@NotNull @Size(max=12) Set<@NotNull @Min(1) @Max(12) Integer> months,
                           @NotBlank @Size(max=180) String source) {}

    @GetMapping("/seasons")
    public List<Season> seasons() {
        return db.sql("select * from produce_groups order by label")
            .query((r,i)->new Season(r.getString("crop"),r.getString("label"),r.getString("family"),
              List.of((Integer[])r.getArray("months").getArray()),r.getString("source"))).list();
    }

    @PutMapping("/admin/seasons/{crop}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void edit(@PathVariable String crop,@Valid @RequestBody Guidance input) {
        String months=input.months().stream().sorted().map(Object::toString).collect(java.util.stream.Collectors.joining(","));
        if(db.sql("update produce_groups set months=cast(? as integer[]),source=? where crop=?")
            .params("{"+months+"}",input.source().strip(),crop).update()==0) throw missing("Crop");
    }

    @GetMapping("/harvest")
    public List<MarketApi.ProductView> harvest(@RequestParam int month,
            @RequestParam(defaultValue="") String family,@RequestParam(defaultValue="") String crop,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="12") int size) {
        if(size<1 || size>12 || month<1 || month>12 || page<0 || page>100000) throw invalid("Invalid month or page.");
        var ids=db.sql("""
            select p.id from products p join produce_groups g on g.crop=p.crop
            join farmer_profiles f on f.user_id=p.farmer_id join users u on u.id=f.user_id
            join inventory i on i.product_id=p.id
            where ?=any(g.months) and (?='' or g.family=?) and (?='' or g.crop=?)
             and p.published and not p.moderated and not p.archived and f.verified and u.enabled
            order by (i.available_qty>0) desc,p.id limit ? offset ?
            """).params(month,family,family,crop,crop,size,page*size).query(Long.class).list();
        var found=products.findAllByIdInOrderById(ids).stream().filter(Product::visible)
            .collect(java.util.stream.Collectors.toMap(Product::getId,Product::view));
        return ids.stream().map(found::get).filter(Objects::nonNull).toList();
    }

    public record Offer(MarketApi.ProductView listing,String farm,String district,boolean verified,BigDecimal perUnit) {}

    @GetMapping("/compare/{id}")
    public List<Offer> compare(@PathVariable long id,@RequestParam(defaultValue="1000") int grams) {
        var base=catalog.detail(id);
        if(grams!=1000 && (grams!=500 || base.unit()!=MarketApi.Unit.KG)) throw invalid("Incompatible measurement.");
        if(base.crop()==null || base.variety()==null || base.variety().isBlank()) return List.of();
        var ids=db.sql("""
            select p.id from products p join farmer_profiles f on f.user_id=p.farmer_id join users u on u.id=f.user_id
            where crop=? and lower(variety)=lower(?) and unit=?
            and p.published and not p.archived and not p.moderated and f.verified and u.enabled
            """).params(base.crop(),base.variety(),base.unit().name()).query(Long.class).list();
        return products.findAllByIdInOrderById(ids).stream().filter(Product::visible)
            .map(p->new Offer(p.view(),p.farmer.farmName,p.farmer.district,p.farmer.verified,
                p.price.multiply(BigDecimal.valueOf(grams,3)).setScale(2,java.math.RoundingMode.HALF_UP)))
            .sorted(Comparator.comparing(Offer::perUnit)).toList();
    }

    @GetMapping("/me/favourites")
    public List<String> favourites() {
        return db.sql("""
            select slug from favourite_farms b join farmer_profiles f on f.user_id=b.farmer_id
            join users u on u.id=f.user_id where b.customer_id=? and f.verified and u.enabled
            """).param(actor.customer().id).query(String.class).list();
    }

    @PutMapping("/me/favourites/{slug}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void follow(@PathVariable String slug) {
        catalog.store(slug);
        db.sql("insert into favourite_farms select ?,user_id from farmer_profiles where slug=? on conflict do nothing")
            .params(actor.customer().id,slug).update();
    }

    @DeleteMapping("/me/favourites/{slug}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void unfollow(@PathVariable String slug) {
        db.sql("delete from favourite_farms where customer_id=? and farmer_id=(select user_id from farmer_profiles where slug=?)")
            .params(actor.customer().id,slug).update();
    }
}
