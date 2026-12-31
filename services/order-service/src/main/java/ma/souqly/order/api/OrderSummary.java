package ma.souqly.order.api;

import java.time.Instant;
import java.util.UUID;
import ma.souqly.order.domain.Order;
import ma.souqly.order.domain.OrderStatus;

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
