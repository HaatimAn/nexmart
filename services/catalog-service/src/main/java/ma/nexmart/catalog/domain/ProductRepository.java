package ma.nexmart.catalog.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository {

  /**
   * @return le produit enregistré, avec son identifiant
   */
  Product add(Product product);

  Optional<Product> findByIdAndStatus(Long id, ProductStatus status);

  /** Le vendeur fait partie de la recherche : on ne trouve jamais le produit d'un autre (RG-07). */
  Optional<Product> findByIdAndVendorId(Long id, Long vendorId);

  List<Product> findByIdInAndStatus(Collection<Long> ids, ProductStatus status);
}
