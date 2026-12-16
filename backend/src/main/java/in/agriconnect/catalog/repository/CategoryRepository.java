package in.agriconnect.catalog.repository;

import in.agriconnect.catalog.entity.Category;
import java.util.List;
import org.springframework.data.repository.Repository;

public interface CategoryRepository extends Repository<Category, Long> {
    List<Category> findAllByOrderByDisplayOrderAsc();
    long count();
    java.util.Optional<Category> findBySlug(String slug);
}
