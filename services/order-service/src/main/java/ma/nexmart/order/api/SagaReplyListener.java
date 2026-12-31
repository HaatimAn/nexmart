package ma.nexmart.order.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import ma.nexmart.chassis.messaging.Envelope;
import ma.nexmart.order.application.OrderSagaOrchestrator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Transmet à la saga les réponses du stock et du paiement. */
@Component
class SagaReplyListener {

  private static final Logger log = LoggerFactory.getLogger(SagaReplyListener.class);

  private final ObjectMapper json;
  private final OrderSagaOrchestrator saga;

  SagaReplyListener(ObjectMapper json, OrderSagaOrchestrator saga) {
    this.json = json;
    this.saga = saga;
  }

  @KafkaListener(topics = {"inventory.events.v1", "payment.events.v1"})
  public void on(String message) throws JsonProcessingException {
    Envelope envelope = json.readValue(message, Envelope.class);
    UUID messageId = envelope.eventId();
    UUID orderId = UUID.fromString(envelope.correlationId());
    switch (envelope.type()) {
      case "inventory.StockReserved" -> saga.onStockReserved(messageId, orderId);
      case "inventory.StockReservationFailed" -> saga.onStockReservationFailed(messageId, orderId);
      case "inventory.StockCommitFailed" -> saga.onStockCommitFailed(messageId, orderId);
      case "payment.PaymentAuthorized" -> saga.onPaymentAuthorized(messageId, orderId);
      case "payment.PaymentDeclined" -> saga.onPaymentDeclined(messageId, orderId);
      default -> log.debug("Type ignoré : {}", envelope.type());
    }
  }
}
