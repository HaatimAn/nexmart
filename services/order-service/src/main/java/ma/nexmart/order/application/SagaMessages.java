package ma.nexmart.order.application;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import ma.nexmart.order.domain.Order;

/** Contenu des commandes et événements envoyés par la saga. */
final class SagaMessages {

  static final String INVENTORY_COMMANDS = "inventory.commands.v1";
  static final String PAYMENT_COMMANDS = "payment.commands.v1";
  static final String ORDER_EVENTS = "order.events.v1";

  record ReserveStock(UUID orderId, List<Line> lines) {
    static ReserveStock of(Order order) {
      return new ReserveStock(
          order.getId(),
          order.getLines().stream()
              .map(line -> new Line(line.getProductId(), line.getQuantity()))
              .toList());
    }
  }

  record Line(Long productId, int quantity) {}

  record ReleaseStock(UUID orderId) {}

  record CommitStock(UUID orderId) {}

  record AuthorizePayment(UUID orderId, Money amount, String paymentToken) {}

  record RefundPayment(UUID orderId) {}

  record OrderConfirmed(UUID orderId, String customerId, String customerEmail, Money total) {}

  /** Contenu de OrderCancelled et de OrderRejected. */
  record OrderFailed(UUID orderId, String customerId, String customerEmail, String reason) {}

  record Money(@JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount, String currency) {
    static Money mad(BigDecimal amount) {
      return new Money(amount, "MAD");
    }
  }

  private SagaMessages() {}
}
