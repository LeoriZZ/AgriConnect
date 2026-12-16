package in.agriconnect.catalog.controller;

import in.agriconnect.catalog.dto.CategorySummary;
import in.agriconnect.catalog.service.CategoryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CategoryController {
    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/categories")
    public List<CategorySummary> categories() {
        return service.listCategories();
    }
}
