package in.agriconnect.market;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import static in.agriconnect.market.MarketApi.*;

@RestController
@RequestMapping("/api/v1/me")
public class BasketController {
    private final BasketService baskets;

    BasketController(BasketService baskets) { this.baskets = baskets; }

    @GetMapping("/cart")
    public Cart cart() { return baskets.cart(); }

    @PostMapping("/cart/{productId}")
    public Cart add(@PathVariable long productId, @Valid @RequestBody Quantity input) {
        return baskets.change(productId, input.quantity(), true);
    }

    @PutMapping("/cart/{productId}")
    public Cart set(@PathVariable long productId, @Valid @RequestBody Quantity input) {
        return baskets.change(productId, input.quantity(), false);
    }

    @DeleteMapping("/cart/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable long productId) { baskets.remove(productId); }

    @DeleteMapping("/cart")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear() { baskets.clear(); }

    @GetMapping("/wishlist/page")
    public Results<ProductView> saved(@RequestParam(defaultValue="0") int page) { return baskets.saved(page); }

    @GetMapping("/wishlist/ids")
    public List<Long> savedIds() { return baskets.savedIds(); }

    @GetMapping("/wishlist")
    public List<ProductView> wishlist() { return baskets.wishlist(); }

    @PutMapping("/wishlist/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void save(@PathVariable long productId) { baskets.save(productId); }

    @DeleteMapping("/wishlist/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forget(@PathVariable long productId) { baskets.forget(productId); }

    @GetMapping("/addresses")
    public List<AddressView> addresses() { return baskets.addresses(); }
}
