package ma.nexmart.inventory.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.UUID;
import ma.nexmart.chassis.messaging.Envelope;
import ma.nexmart.inventory.application.ReservationService;
import ma.nexmart.inventory.application.StockLine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class InventoryCommandListener {

  private static final Logger log = LoggerFactory.getLogger(InventoryCommandListener.class);

  private final ObjectMapper json;
  private final ReservationService reservations;

  InventoryCommandListener(ObjectMapper json, ReservationService reservations) {
    this.json = json;
    this.reservations = reservations;
  }

  @KafkaListener(topics = "inventory.commands.v1")
  public void on(String message) throws JsonProcessingException {
    Envelope envelope = json.readValue(message, Envelope.class);
    Command command = json.treeToValue(envelope.payload(), Command.class);
    switch (envelope.type()) {
      case "order.ReserveStock" ->
          reservations.reserve(envelope.eventId(), command.orderId(), command.lines());
      case "order.ReleaseStock" -> reservations.release(envelope.eventId(), command.orderId());
      case "order.CommitStock" -> reservations.commit(envelope.eventId(), command.orderId());
      default -> log.debug("Type ignoré : {}", envelope.type());
    }
  }

  /** {@code lines} n'est présent que dans ReserveStock. */
  record Command(UUID orderId, List<StockLine> lines) {}
}
