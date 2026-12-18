package in.agriconnect.market;

import in.agriconnect.catalog.repository.CategoryRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static in.agriconnect.market.MarketApi.*;
import static in.agriconnect.market.MarketException.*;

@Service
@Transactional(readOnly = true)
class CatalogService {
    private final Products products;
    private final CategoryRepository categories;
    private final Farmers farmers;
    private final CurrentActor actor;
    private final MarketQueries queries;

    private final in.agriconnect.security.RuntimeMode mode;
    private final MediaService media;
    private final Inbox inbox;
    CatalogService(Inbox inbox,in.agriconnect.security.RuntimeMode mode, MediaService media, Products products, CategoryRepository categories, Farmers farmers,
                   CurrentActor actor, MarketQueries queries) {
        this.inbox = inbox;
        this.mode = mode;
        this.media = media;
        this.products = products;
        this.categories = categories;
        this.farmers = farmers;
        this.actor = actor;
        this.queries = queries;
    }

    record FarmPreview(Storefront farm,List<ProductView> samples) {}

    List<Storefront> options() {
        return queries.directory(0,List.of(),true).stream().map(MarketQueries.Preview::farm).toList();
    }

    Map<Long,ProductView> cards(List<Long> ids) { return queries.cards(ids); }

    Results<FarmPreview> directory(int page,List<String> slugs) {
        if(slugs.size()>16) throw invalid("Select up to 16 farms.");
        if (page<0 || page>100000) throw invalid("Invalid page.");
        var rows = queries.directory(page,slugs,false);
        var ids = rows.stream().flatMap(r -> r.ids().stream()).toList();
        var byFarm = cards(ids);
        var previews = rows.stream().map(row -> new FarmPreview(row.farm(),
            row.ids().stream().map(byFarm::get).filter(Objects::nonNull).toList())).toList();
        return new Results<>(previews,page,16,rows.isEmpty()?0:rows.getFirst().total());
    }

    Map<String,Boolean> environment() { return Map.of("lab",mode.lab(),"preview",mode.demo()); }

    Results<ProductView> hidden(Search filter) { return search(filter,null,false,true); }

    ProductView detail(long id) {
        return products.findDetailedByIdAndArchivedFalse(id).filter(Product::visible).orElseThrow(() -> missing("Product")).view();
    }

    Results<ProductView> search(Search filter, String storefront, boolean mine) {
        return search(filter,storefront,mine,false);
    }

    private Results<ProductView> search(Search filter, String storefront, boolean mine, boolean hidden) {
        Long owner = mine ? actor.farmer().id : null;
        if (filter.minPrice() != null && filter.maxPrice() != null
                && filter.minPrice().compareTo(filter.maxPrice()) > 0) throw invalid("Invalid price range.");
        if (storefront != null) store(storefront);
        String farmer = storefront == null ? filter.farmer() : storefront;
        Specification<Product> spec = (root, query, cb) -> {
            var match = new ArrayList<Predicate>();
            match.add(cb.isFalse(root.get("archived")));
            if (hidden) {
                match.add(cb.isTrue(root.get("moderated")));
            } else if (owner != null) {
                match.add(cb.equal(root.get("farmer").get("id"),owner));
            } else {
                match.add(cb.isTrue(root.get("published")));
                match.add(cb.isFalse(root.get("moderated")));
                match.add(cb.isTrue(root.get("farmer").get("verified")));
                match.add(cb.isTrue(root.get("farmer").get("user").get("enabled")));
            }
            if (filter.q() != null) {
                String term = filter.q().strip().toLowerCase(Locale.ROOT);
                match.add(cb.gt(cb.locate(cb.lower(root.get("name")), term), 0));
            }
            if (filter.category() != null) match.add(cb.equal(root.get("category").get("slug"), filter.category()));
            if (farmer != null) match.add(cb.equal(root.get("farmer").get("slug"), farmer));
            if (filter.minPrice() != null) match.add(cb.ge(root.get("price"), filter.minPrice()));
            if (filter.maxPrice() != null) match.add(cb.le(root.get("price"), filter.maxPrice()));
            if (filter.available() != null) {
                var qty = root.get("inventory").<java.math.BigDecimal>get("availableQty");
                match.add(filter.available() ? cb.gt(qty, 0) : cb.equal(qty, 0));
            }
            return cb.and(match.toArray(Predicate[]::new));
        };
        var order = switch (Objects.requireNonNullElse(filter.sort(), SortBy.NEWEST)) {
            case PRICE_ASC -> Sort.by("price");
            case PRICE_DESC -> Sort.by("price").descending();
            case NAME -> Sort.by(Sort.Order.asc("name").ignoreCase());
            case NEWEST -> Sort.by("createdAt").descending();
        };
        int page = Objects.requireNonNullElse(filter.page(), 0);
        int size = Objects.requireNonNullElse(filter.size(), 20);
        if(!mine && !hidden && farmer==null && filter.q()==null && filter.category()==null &&
                filter.minPrice()==null && filter.maxPrice()==null && !Boolean.FALSE.equals(filter.available())
                && (filter.sort()==null || filter.sort()==SortBy.NEWEST))
            return queries.latest(page,size,Boolean.TRUE.equals(filter.available()));
        var result = products.findAll(spec, PageRequest.of(page, size, order.and(Sort.by("id").descending())));
        return new Results<>(result.map(Product::view).getContent(), page, size, result.getTotalElements());
    }

    @Transactional
    ProductView create(Listing input) {
        if (input.initialStock() == null) throw invalid("initialStock is required.");
        var product = new Product();
        product.farmer = actor.farmer();
        product.unit = input.unit();
        product.published = product.farmer.verified;
        product.inventory = new Inventory();
        product.inventory.product = product;
        stock(product, input.initialStock());
        apply(product, input);
        return products.saveAndFlush(product).view();
    }

    @Transactional
    ProductView edit(long id, Listing input) {
        var product = owned(id);
        if (input.initialStock() != null) throw invalid("Use the stock endpoint to change quantities.");
        if (product.unit != input.unit()) throw invalid("Create a new listing to change the unit.");
        // Delete removed rows before reusing their unique display positions.
        product.images.clear();
        products.flush();
        apply(product, input);
        products.flush();
        return product.view();
    }

    private void apply(Product p, Listing input) {
        p.name = input.name().strip();
        p.description = input.description().strip();
        p.price = input.price();
        p.category = categories.findBySlug(input.category()).orElseThrow(() -> invalid("Unknown category."));
        p.harvestDate = input.harvestDate();
        if(input.crop()!=null && !queries.validCrop(input.crop())) throw invalid("Unknown crop.");
        p.crop=input.crop();
        p.variety=input.variety()==null ? null : input.variety().strip();
        p.growing=input.growing();
        p.storage=input.storage();
        p.expected=input.expected();
        p.batch=input.batch();
        p.touch();
        var keys = new HashSet<String>();
        for (var photo : input.images()) {
            if (!keys.add(photo.storageKey())) throw invalid("Duplicate image key.");
            media.checkOwner(photo.storageKey(), p.farmer.id);
            var image = new ProductImage();
            image.product = p;
            image.position = p.images.size();
            image.storageKey = photo.storageKey();
            image.altText = photo.altText().strip();
            p.images.add(image);
        }
    }

    private Product owned(long id) {
        Farmer farmer = actor.farmer();
        queries.lockProducts(List.of(id));
        var product = products.findDetailedByIdAndArchivedFalse(id).orElseThrow(() -> missing("Product"));
        if (!product.farmer.id.equals(farmer.id)) throw missing("Product");
        return product;
    }

    @Transactional
    ProductView updateStock(long id, Stock input) {
        var p = owned(id);
        boolean above = p.inventory.availableQty.compareTo(p.inventory.lowStockThreshold)>0;
        stock(p, input);
        if(above && p.inventory.availableQty.compareTo(p.inventory.lowStockThreshold)<=0)
            inbox.send(p.farmer.id,"Low stock · "+p.name,"farmer/inventory");
        p.touch();
        products.flush();
        return p.view();
    }

    @Transactional
    ProductView publish(long id, boolean publish) {
        var p = owned(id);
        if (publish && (!p.farmer.verified || p.moderated)) throw forbidden();
        p.published = publish;
        products.flush();
        return p.view();
    }

    private void stock(Product p, Stock input) {
        Rules.measurement(p.unit, input.availableQty());
        Rules.measurement(p.unit, input.lowStockThreshold());
        p.inventory.availableQty = input.availableQty();
        p.inventory.lowStockThreshold = input.lowStockThreshold();
    }

    @Transactional
    void archive(long id) { owned(id).archived = true; }

    Storefront store(String slug) {
        Farmer f = slug == null ? actor.farmer() : farmers.findBySlugAndVerifiedTrueAndUserEnabledTrue(slug)
                .orElseThrow(() -> missing("Farm"));
        return new Storefront(f.slug, f.farmName, f.district, f.verified, f.user.demo,
                f.description, f.city, f.state, f.specialties, f.publicName, f.latitude, f.longitude, queries.families(f.id));
    }

    StockSummary summary() { return queries.inventory(actor.farmer().id); }
    Sales sales() { return queries.sales(actor.farmer().id); }

    List<StockLine> low() {
        return products.low(actor.farmer().id).stream().map(p -> new StockLine(p.id, p.name, p.unit,
                p.inventory.availableQty, p.inventory.lowStockThreshold)).toList();
    }
}
