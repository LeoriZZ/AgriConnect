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

    @GetMapping("/farmers")
    public Results<CatalogService.FarmPreview> directory(@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="") List<String> slugs) {
        return service.directory(page,slugs);
    }

    @GetMapping("/farm-options")
    public List<Storefront> options() { return service.options(); }

    @GetMapping("/environment")
    public java.util.Map<String,Boolean> environment() { return service.environment(); }

    @GetMapping("/admin/products")
    public Results<ProductView> hidden(@ParameterObject @Valid @ModelAttribute Search filter) {
        return service.hidden(filter);
    }

    @GetMapping("/products")
    public Results<ProductView> products(@ParameterObject @Valid @ModelAttribute Search filter) {
        return service.search(filter, null, false);
    }

    @GetMapping("/products/{id}")
    public ProductView product(@PathVariable long id) { return service.detail(id); }

    @GetMapping("/farmers/{slug}")
    public Storefront store(@PathVariable String slug) { return service.store(slug); }

    @GetMapping("/farmers/{slug}/products")
    public Results<ProductView> storeProducts(@PathVariable String slug,
            @ParameterObject @Valid @ModelAttribute Search filter) {
        return service.search(filter, slug, false);
    }

    @GetMapping("/me/products")
    public Results<ProductView> myProducts(@ParameterObject @Valid @ModelAttribute Search filter) {
        return service.search(filter, null, true);
    }

    @PutMapping("/me/products/{id}/publication")
    public ProductView publish(@PathVariable long id, @Valid @RequestBody AccountApi.Publication input) {
        return service.publish(id, input.published());
    }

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
