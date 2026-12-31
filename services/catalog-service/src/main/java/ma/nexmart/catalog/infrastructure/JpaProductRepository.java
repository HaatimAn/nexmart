package ma.nexmart.catalog.infrastructure;

import java.math.BigDecimal;
import ma.nexmart.catalog.application.ProductSearch;
import ma.nexmart.catalog.domain.Product;
import ma.nexmart.catalog.domain.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JpaProductRepository
    extends JpaRepository<Product, Long>, ProductRepository, ProductSearch {

  @Override
  default Product add(Product product) {
    return save(product);
  }

  @Override
  @Query(
      """
      SELECT p FROM Product p
      WHERE p.status = ma.nexmart.catalog.domain.ProductStatus.ACTIVE
        AND (:category = '' OR p.categoryId IN (SELECT c.id FROM Category c WHERE c.slug = :category))
        AND LOWER(p.name) LIKE LOWER(CONCAT('%', :text, '%'))
        AND p.price BETWEEN :minPrice AND :maxPrice
      """)
  Page<Product> search(
      @Param("category") String category,
      @Param("text") String text,
      @Param("minPrice") BigDecimal minPrice,
      @Param("maxPrice") BigDecimal maxPrice,
      Pageable page);
}
