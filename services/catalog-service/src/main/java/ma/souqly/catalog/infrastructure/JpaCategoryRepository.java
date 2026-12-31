package ma.souqly.catalog.infrastructure;

import ma.souqly.catalog.domain.Category;
import ma.souqly.catalog.domain.CategoryRepository;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaCategoryRepository extends JpaRepository<Category, Long>, CategoryRepository {}
