package ma.nexmart.order.infrastructure;

import java.util.Optional;
import java.util.UUID;
import ma.nexmart.order.application.OrderQueries;
import ma.nexmart.order.domain.Order;
import ma.nexmart.order.domain.OrderRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Les lignes sont chargées avec la commande : une seule requête SQL, pas de chargement tardif. */
public interface JpaOrderRepository
    extends JpaRepository<Order, UUID>, OrderRepository, OrderQueries {

  @Override
  default void add(Order order) {
    save(order);
  }

  @Override
  @EntityGraph(attributePaths = "lines")
  Optional<Order> findById(UUID id);

  @Override
  @EntityGraph(attributePaths = "lines")
  Optional<Order> findByIdAndCustomerId(UUID id, String customerId);
}
