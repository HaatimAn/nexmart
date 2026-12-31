package ma.nexmart.order.api;

import java.time.Instant;
import java.util.UUID;
import ma.nexmart.order.domain.Order;
import ma.nexmart.order.domain.OrderStatus;

/** Commande dans une liste, sans ses lignes. */
record OrderSummary(UUID id, OrderStatus status, OrderResponse.Money total, Instant createdAt) {

  static OrderSummary from(Order order) {
    return new OrderSummary(
        order.getId(),
        order.getStatus(),
        new OrderResponse.Money(order.getTotalAmount(), "MAD"),
        order.getCreatedAt());
  }
}
