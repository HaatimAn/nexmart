package ma.nexmart.order.application;

import java.util.UUID;
import ma.nexmart.order.domain.Order;
import ma.nexmart.order.domain.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Enregistre la commande, sa clé d'idempotence et le premier message en une transaction. */
@Service
public class OrderRegistrar {

  private final OrderRepository orders;
  private final IdempotencyStore idempotency;
  private final OrderSagaOrchestrator saga;

  public OrderRegistrar(
      OrderRepository orders, IdempotencyStore idempotency, OrderSagaOrchestrator saga) {
    this.orders = orders;
    this.idempotency = idempotency;
    this.saga = saga;
  }

  /** Deux clics simultanés : le second attend le premier, puis reçoit la même commande. */
  @Transactional
  public Order register(UUID idempotencyKey, Order order, String paymentToken) {
    UUID owner = idempotency.claim(idempotencyKey, order.getCustomerId(), order.getId());
    if (!owner.equals(order.getId())) {
      return orders.findById(owner).orElseThrow();
    }
    orders.add(order);
    saga.start(order, paymentToken);
    return order;
  }
}
