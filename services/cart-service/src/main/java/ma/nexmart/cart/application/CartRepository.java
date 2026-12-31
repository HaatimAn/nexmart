package ma.nexmart.cart.application;

import java.util.Map;
import java.util.UUID;

public interface CartRepository {

  /** Quantité par produit, trié par identifiant de produit. */
  Map<Long, Integer> find(String customerId);

  /** Fixe la quantité et prolonge la vie du panier. */
  void put(String customerId, Long productId, int quantity);

  void remove(String customerId, Long productId);

  /** Vide le panier, une seule fois par message. */
  void clearOnce(UUID messageId, String customerId);
}
