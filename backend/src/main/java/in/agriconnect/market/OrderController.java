package in.agriconnect.market;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;
import static in.agriconnect.market.MarketApi.*;

@RestController
@RequestMapping("/api/v1/me")
public class OrderController {
    private final OrderService service;

    OrderController(OrderService service) { this.service = service; }

    @PostMapping("/orders")
    public OrderView checkout(@RequestBody @Valid Checkout input) { return service.checkout(input); }

    @GetMapping("/orders/page")
    public Results<OrderView> historyPage(@RequestParam(defaultValue="0") int page) {
        return service.page(page,false,"","","","");
    }

    @GetMapping("/received-orders/page")
    public Results<OrderView> receivedPage(@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="") String q, @RequestParam(defaultValue="") String status,
            @RequestParam(defaultValue="") String from, @RequestParam(defaultValue="") String until) {
        return service.page(page,true,q,status,from,until);
    }

    @GetMapping("/received-orders/analytics")
    public MarketQueries.Analytics analytics() { return service.analytics(); }

    @GetMapping("/orders")
    public List<OrderView> history() { return service.history(); }

    @GetMapping("/orders/{id}")
    public OrderView order(@PathVariable UUID id) { return service.detail(id); }

    @PostMapping("/orders/{id}/cancel")
    public OrderView cancel(@PathVariable UUID id) { return service.cancel(id); }

    @GetMapping("/received-orders")
    public List<OrderView> received() { return service.received(); }

    @PutMapping("/received-orders/{id}/status")
    public OrderView change(@PathVariable UUID id, @Valid @RequestBody Transition input) {
        return service.advance(id, input.status());
    }
}
