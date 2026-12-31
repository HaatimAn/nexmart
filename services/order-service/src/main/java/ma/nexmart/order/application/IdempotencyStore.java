package ma.nexmart.order.application;

import java.util.Optional;
import java.util.UUID;

public interface IdempotencyStore {

  Optional<UUID> findOrderId(UUID key, String customerId);

  /**
   * Associe la clé à la commande si elle est libre.
   *
   * @return la commande qui détient la clé : la nouvelle, ou celle créée par une requête précédente
   */
  UUID claim(UUID key, String customerId, UUID orderId);
}
