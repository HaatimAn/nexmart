package ma.nexmart.payment.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.UUID;
import ma.nexmart.chassis.messaging.Outbox;
import ma.nexmart.chassis.messaging.ProcessedMessages;
import ma.nexmart.payment.domain.Payment;
import ma.nexmart.payment.domain.PaymentRepository;
import ma.nexmart.payment.domain.PaymentStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

  private static final String TOPIC = "payment.events.v1";

  private final PaymentRepository payments;
  private final PaymentGateway gateway;
  private final ProcessedMessages processedMessages;
  private final Outbox outbox;
  private final Clock clock;

  public PaymentService(
      PaymentRepository payments,
      PaymentGateway gateway,
      ProcessedMessages processedMessages,
      Outbox outbox,
      Clock clock) {
    this.payments = payments;
    this.gateway = gateway;
    this.processedMessages = processedMessages;
    this.outbox = outbox;
    this.clock = clock;
  }

  /** Une commande n'est débitée qu'une fois : une relance reçoit la réponse déjà donnée. */
  @Transactional
  public void authorize(UUID messageId, UUID orderId, BigDecimal amount, String paymentToken) {
    if (!processedMessages.markProcessed(messageId)) {
      return;
    }
    Payment payment =
        payments
            .findByOrderId(orderId)
            .orElseGet(() -> requestAuthorization(orderId, amount, paymentToken));
    switch (payment.getStatus()) {
      case AUTHORIZED -> publish("PaymentAuthorized", new PaymentAuthorized(orderId));
      case DECLINED ->
          publish("PaymentDeclined", new PaymentDeclined(orderId, "PAYMENT_DECLINED"));
      case REFUNDED -> {} // la commande est déjà annulée et remboursée
    }
  }

  @Transactional
  public void refund(UUID messageId, UUID orderId) {
    if (!processedMessages.markProcessed(messageId)) {
      return;
    }
    payments
        .findByOrderId(orderId)
        .filter(payment -> payment.getStatus() == PaymentStatus.AUTHORIZED)
        .ifPresent(
            payment -> {
              gateway.refund(payment.getPspReference());
              payment.markRefunded();
              publish("PaymentRefunded", new PaymentRefunded(orderId));
            });
  }

  private Payment requestAuthorization(UUID orderId, BigDecimal amount, String paymentToken) {
    Payment payment =
        gateway
            .authorize(orderId, amount, paymentToken)
            .map(reference -> Payment.authorized(orderId, amount, reference, clock.instant()))
            .orElseGet(() -> Payment.declined(orderId, amount, clock.instant()));
    payments.add(payment);
    return payment;
  }

  private void publish(String type, PaymentEvent event) {
    outbox.publish(TOPIC, "payment." + type, event.orderId().toString(), event);
  }

  private sealed interface PaymentEvent {
    UUID orderId();
  }

  record PaymentAuthorized(UUID orderId) implements PaymentEvent {}

  record PaymentDeclined(UUID orderId, String reason) implements PaymentEvent {}

  record PaymentRefunded(UUID orderId) implements PaymentEvent {}
}
