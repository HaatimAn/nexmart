package ma.nexmart.order.domain;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository {

  void add(Order order);

  Optional<Order> findById(UUID id);

  /** Le propriétaire fait partie de la recherche : on ne trouve jamais la commande d'un autre. */
  Optional<Order> findByIdAndCustomerId(UUID id, String customerId);
}
