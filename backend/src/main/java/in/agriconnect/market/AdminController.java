package in.agriconnect.market;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import static in.agriconnect.market.AccountApi.*;
import static in.agriconnect.market.MarketApi.Results;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    private final AdminService admin;
    AdminController(AdminService admin) { this.admin = admin; }

    @GetMapping("/users")
    public Results<UserView> users(@RequestParam(defaultValue="") String q,
            @RequestParam(required=false) Role role, @RequestParam(required=false) Status status,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return admin.users(q,role,status,page,size);
    }

    @PutMapping("/users/{id}/status")
    public UserView state(@PathVariable long id, @Valid @RequestBody StateChange input) {
        return admin.state(id,input);
    }

    @GetMapping("/farmers")
    public Results<FarmView> farmers(@RequestParam(defaultValue="") String q, @RequestParam(defaultValue="PENDING") Verification status,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return admin.applications(q,status,page,size);
    }

    @PutMapping("/farmers/{id}/verification")
    public FarmView review(@PathVariable long id, @Valid @RequestBody Review input) {
        return admin.review(id,input);
    }

    @PutMapping("/products/{id}/moderation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void moderate(@PathVariable long id, @Valid @RequestBody Moderation input) {
        admin.moderate(id,input);
    }

    @GetMapping("/metrics")
    public Metrics metrics() { return admin.metrics(); }
}
