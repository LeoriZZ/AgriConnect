package in.agriconnect.market;

import jakarta.validation.Valid;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import static in.agriconnect.market.MarketApi.*;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {
    private final CatalogService service;

    CatalogController(CatalogService service) { this.service = service; }

    @GetMapping("/products")
    public Results<ProductView> products(@ParameterObject @Valid @ModelAttribute Search filter) {
        return service.search(filter, null);
    }

    @GetMapping("/products/{id}")
    public ProductView product(@PathVariable long id) { return service.detail(id); }

    @GetMapping("/farmers/{slug}")
    public Storefront store(@PathVariable String slug) { return service.store(slug); }

    @GetMapping("/farmers/{slug}/products")
    public Results<ProductView> storeProducts(@PathVariable String slug,
            @ParameterObject @Valid @ModelAttribute Search filter) {
        return service.search(filter, slug);
    }

    @GetMapping("/me/farm")
    public Storefront profile() { return service.store(null); }

    @PostMapping("/me/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductView create(@Valid @RequestBody Listing input) { return service.create(input); }

    @PutMapping("/me/products/{id}")
    public ProductView edit(@PathVariable long id, @Valid @RequestBody Listing input) {
        return service.edit(id, input);
    }

    @DeleteMapping("/me/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(@PathVariable long id) { service.archive(id); }

    @PutMapping("/me/products/{id}/stock")
    public ProductView stock(@PathVariable long id, @Valid @RequestBody Stock input) {
        return service.updateStock(id, input);
    }

    @GetMapping("/me/inventory")
    public StockSummary summary() { return service.summary(); }

    @GetMapping("/me/inventory/low")
    public List<StockLine> low() { return service.low(); }

    @GetMapping("/me/sales")
    public Sales sales() { return service.sales(); }
}
