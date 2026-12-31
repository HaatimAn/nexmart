package ma.nexmart.cart.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.nexmart.cart.application.CartService;
import ma.nexmart.chassis.messaging.Envelope;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Le panier est vidé quand la commande est confirmée, pas avant : un échec ne perd rien. */
@Component
class OrderEventListener {

  private final ObjectMapper json;
  private final CartService carts;

  OrderEventListener(ObjectMapper json, CartService carts) {
    this.json = json;
    this.carts = carts;
  }

  @KafkaListener(topics = "order.events.v1")
  public void on(String message) throws JsonProcessingException {
    Envelope envelope = json.readValue(message, Envelope.class);
    if ("order.OrderConfirmed".equals(envelope.type())) {
      carts.onOrderConfirmed(
          envelope.eventId(), envelope.payload().required("customerId").asText());
    }
  }
}
