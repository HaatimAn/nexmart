package ma.souqly.order.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import ma.souqly.order.domain.Order;
import ma.souqly.order.domain.OrderLine;
import ma.souqly.order.domain.OrderStatus;

record OrderResponse(
    UUID id,
    OrderStatus status,
    String failureReason,
    Money total,
    List<Line> lines,
    Instant createdAt) {

  record Line(Long productId, String productName, Money unitPrice, int quantity) {}

  record Money(
      @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount, String currency) {}

  static OrderResponse from(Order order) {
    return new OrderResponse(
        order.getId(),
        order.getStatus(),
        order.getFailureReason(),
        mad(order.getTotalAmount()),
        order.getLines().stream().map(OrderResponse::toLine).toList(),
        order.getCreatedAt());
  }

  private static Line toLine(OrderLine line) {
    return new Line(
        line.getProductId(), line.getProductName(), mad(line.getUnitPrice()), line.getQuantity());
  }

  private static Money mad(BigDecimal amount) {
    return new Money(amount, "MAD");
  }
}
