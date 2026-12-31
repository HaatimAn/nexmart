package ma.nexmart.catalog.application;

import java.math.BigDecimal;
import ma.nexmart.catalog.domain.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProductSearch {

  /** Produits en vente. Une catégorie ou un texte vide ne filtre rien. */
  Page<Product> search(
      String category, String text, BigDecimal minPrice, BigDecimal maxPrice, Pageable page);
}
