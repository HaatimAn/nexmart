package ma.nexmart.inventory.domain;

import java.util.Optional;

/** Chaque modification est une seule requête SQL atomique. Elle renvoie 1 si elle a réussi. */
public interface StockRepository {

  Optional<StockItem> findByProductId(Long productId);

  /** Réserve seulement si assez d'unités sont disponibles, sinon renvoie 0. */
  int tryReserve(Long productId, int quantity);

  /** Rend des unités réservées à la vente. */
  int release(Long productId, int quantity);

  /** Sort définitivement du stock des unités réservées et payées. */
  int commit(Long productId, int quantity);
}
