package ma.nexmart.inventory.application;

import java.util.List;
import java.util.UUID;

/** Contenu des événements publiés sur {@code inventory.events.v1}. */
final class InventoryEvents {

  static final String TOPIC = "inventory.events.v1";

  record StockReserved(UUID orderId, List<StockLine> reservations) {}

  record StockReservationFailed(UUID orderId, Long productId, String reason) {}

  record StockCommitFailed(UUID orderId, String reason) {}

  record StockReleased(UUID orderId, List<StockLine> released) {}

  private InventoryEvents() {}
}
