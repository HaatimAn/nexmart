package ma.nexmart.notification.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.nexmart.chassis.messaging.Envelope;
import ma.nexmart.notification.application.NotificationService;
import ma.nexmart.notification.application.OrderNotice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class OrderEventListener {

  private static final Logger log = LoggerFactory.getLogger(OrderEventListener.class);

  private final ObjectMapper json;
  private final NotificationService notifications;

  OrderEventListener(ObjectMapper json, NotificationService notifications) {
    this.json = json;
    this.notifications = notifications;
  }

  @KafkaListener(topics = "order.events.v1")
  public void on(String message) throws JsonProcessingException {
    Envelope envelope = json.readValue(message, Envelope.class);
    OrderNotice notice = json.treeToValue(envelope.payload(), OrderNotice.class);
    switch (envelope.type()) {
      case "order.OrderConfirmed" -> notifications.orderConfirmed(envelope.eventId(), notice);
      case "order.OrderCancelled", "order.OrderRejected" ->
          notifications.orderFailed(envelope.eventId(), notice);
      default -> log.debug("Type ignoré : {}", envelope.type());
    }
  }
}
