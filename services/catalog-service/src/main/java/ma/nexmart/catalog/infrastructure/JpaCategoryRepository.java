package ma.nexmart.catalog.infrastructure;

import ma.nexmart.catalog.domain.Category;
import ma.nexmart.catalog.domain.CategoryRepository;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaCategoryRepository extends JpaRepository<Category, Long>, CategoryRepository {}
