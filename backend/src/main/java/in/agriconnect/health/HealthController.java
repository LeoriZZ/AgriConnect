package in.agriconnect.health;

import in.agriconnect.catalog.service.CategoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    private final CategoryService catalog;

    public HealthController(CategoryService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/api/v1/health")
    public Health health() {
        catalog.checkReadiness();
        return new Health("UP");
    }

    public record Health(String status) {}
}
