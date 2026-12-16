package in.agriconnect.catalog.service;

import in.agriconnect.catalog.dto.CategorySummary;
import in.agriconnect.catalog.repository.CategoryRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CategoryService {
    private final CategoryRepository categories;

    public CategoryService(CategoryRepository categories) {
        this.categories = categories;
    }

    public List<CategorySummary> listCategories() {
        return categories.findAllByOrderByDisplayOrderAsc().stream()
                .map(category -> new CategorySummary(category.getSlug(), category.getName()))
                .toList();
    }

    public void checkReadiness() {
        // A successful query verifies both the connection and migrated schema.
        categories.count();
    }
}
