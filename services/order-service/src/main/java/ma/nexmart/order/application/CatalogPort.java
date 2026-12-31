package ma.nexmart.order.application;

import java.util.Collection;
import java.util.Map;
import ma.nexmart.order.domain.ProductSnapshot;

public interface CatalogPort {

  /**
   * @return les produits en vente, par identifiant ; un produit inconnu ou archivé est absent
   */
  Map<Long, ProductSnapshot> snapshot(Collection<Long> productIds);
}
