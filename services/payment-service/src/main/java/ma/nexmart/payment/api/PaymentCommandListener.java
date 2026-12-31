package ma.nexmart.payment.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.UUID;
import ma.nexmart.chassis.messaging.Envelope;
import ma.nexmart.payment.application.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class PaymentCommandListener {

  private static final Logger log = LoggerFactory.getLogger(PaymentCommandListener.class);

  private final ObjectMapper json;
  private final PaymentService payments;

  PaymentCommandListener(ObjectMapper json, PaymentService payments) {
    this.json = json;
    this.payments = payments;
  }

  @KafkaListener(topics = "payment.commands.v1")
  public void on(String message) throws JsonProcessingException {
    Envelope envelope = json.readValue(message, Envelope.class);
    switch (envelope.type()) {
      case "order.AuthorizePayment" -> {
        var command = json.treeToValue(envelope.payload(), AuthorizePayment.class);
        payments.authorize(
            envelope.eventId(),
            command.orderId(),
            command.amount().amount(),
            command.paymentToken());
      }
      case "order.RefundPayment" -> {
        var command = json.treeToValue(envelope.payload(), RefundPayment.class);
        payments.refund(envelope.eventId(), command.orderId());
      }
      default -> log.debug("Type ignoré : {}", envelope.type());
    }
  }

  record AuthorizePayment(UUID orderId, Amount amount, String paymentToken) {}

  record Amount(BigDecimal amount, String currency) {}

  record RefundPayment(UUID orderId) {}
}
