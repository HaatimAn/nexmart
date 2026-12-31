package ma.nexmart.inventory.application;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import ma.nexmart.chassis.messaging.Outbox;
import ma.nexmart.chassis.messaging.ProcessedMessages;
import ma.nexmart.inventory.application.InventoryEvents.StockCommitFailed;
import ma.nexmart.inventory.application.InventoryEvents.StockReleased;
import ma.nexmart.inventory.application.InventoryEvents.StockReservationFailed;
import ma.nexmart.inventory.application.InventoryEvents.StockReserved;
import ma.nexmart.inventory.domain.Reservation;
import ma.nexmart.inventory.domain.ReservationRepository;
import ma.nexmart.inventory.domain.ReservationStatus;
import ma.nexmart.inventory.domain.StockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Réserve, libère et sort le stock. Une commande est toujours traitée en entier ou pas du tout. */
@Service
public class ReservationService {

  private static final Duration HOLD = Duration.ofMinutes(15); // RG-03

  private final StockRepository stock;
  private final ReservationRepository reservations;
  private final ProcessedMessages processedMessages;
  private final Outbox outbox;
  private final Clock clock;

  public ReservationService(
      StockRepository stock,
      ReservationRepository reservations,
      ProcessedMessages processedMessages,
      Outbox outbox,
      Clock clock) {
    this.stock = stock;
    this.reservations = reservations;
    this.processedMessages = processedMessages;
    this.outbox = outbox;
    this.clock = clock;
  }

  @Transactional
  public void reserve(UUID messageId, UUID orderId, List<StockLine> requested) {
    if (!processedMessages.markProcessed(messageId)) {
      return;
    }
    List<Reservation> existing = reservations.lockByOrderId(orderId);
    if (!existing.isEmpty()) {
      // La saga relance sa demande : on répète la réponse sans réserver une seconde fois.
      if (allHaveStatus(existing, ReservationStatus.ACTIVE)) {
        publish("StockReserved", orderId, new StockReserved(orderId, toLines(existing)));
      }
      return;
    }

    // Ordre fixe des produits : deux commandes concurrentes ne peuvent pas s'interbloquer.
    List<StockLine> lines =
        requested.stream().sorted(Comparator.comparing(StockLine::productId)).toList();
    Long missingProduct = takeAll(lines);
    if (missingProduct != null) {
      publish(
          "StockReservationFailed",
          orderId,
          new StockReservationFailed(orderId, missingProduct, "OUT_OF_STOCK"));
      return;
    }
    var expiresAt = clock.instant().plus(HOLD);
    lines.forEach(
        line ->
            reservations.add(
                new Reservation(orderId, line.productId(), line.quantity(), expiresAt)));
    publish("StockReserved", orderId, new StockReserved(orderId, lines));
  }

  /** Compensation : rend le stock d'une commande annulée. */
  @Transactional
  public void release(UUID messageId, UUID orderId) {
    if (!processedMessages.markProcessed(messageId)) {
      return;
    }
    List<Reservation> held = reservations.lockByOrderId(orderId);
    if (allHaveStatus(held, ReservationStatus.ACTIVE)) {
      giveBack(orderId, held);
      held.forEach(Reservation::markReleased);
    }
  }

  /** La commande est payée : les unités réservées sortent définitivement du stock. */
  @Transactional
  public void commit(UUID messageId, UUID orderId) {
    if (!processedMessages.markProcessed(messageId)) {
      return;
    }
    List<Reservation> held = reservations.lockByOrderId(orderId);
    if (!held.isEmpty() && allHaveStatus(held, ReservationStatus.COMMITTED)) {
      return;
    }
    // Paiement arrivé après l'expiration : on tente de reprendre le stock avant de renoncer.
    boolean secured =
        allHaveStatus(held, ReservationStatus.ACTIVE)
            || (allHaveStatus(held, ReservationStatus.EXPIRED) && takeAll(toLines(held)) == null);
    if (!secured) {
      publish(
          "StockCommitFailed", orderId, new StockCommitFailed(orderId, "RESERVATION_EXPIRED"));
      return;
    }
    for (Reservation reservation : held) {
      stock.commit(reservation.getProductId(), reservation.getQuantity());
      reservation.markCommitted();
    }
  }

  /** Une transaction par commande : les verrous restent courts et pris dans le même ordre. */
  @Transactional
  public void expire(UUID orderId) {
    List<Reservation> held = reservations.lockByOrderId(orderId);
    var now = clock.instant();
    if (!held.isEmpty() && held.stream().allMatch(r -> r.isExpiredAt(now))) {
      giveBack(orderId, held);
      held.forEach(Reservation::markExpired);
    }
  }

  /**
   * Prend toutes les lignes ou aucune.
   *
   * @return le produit manquant, ou {@code null} si tout est réservé
   */
  private Long takeAll(List<StockLine> lines) {
    List<StockLine> taken = new ArrayList<>();
    for (StockLine line : lines) {
      if (stock.tryReserve(line.productId(), line.quantity()) == 0) {
        // On rend ce qui vient d'être pris, dans la même transaction : personne ne l'a vu.
        taken.forEach(t -> stock.release(t.productId(), t.quantity()));
        return line.productId();
      }
      taken.add(line);
    }
    return null;
  }

  private void giveBack(UUID orderId, List<Reservation> held) {
    held.forEach(r -> stock.release(r.getProductId(), r.getQuantity()));
    publish("StockReleased", orderId, new StockReleased(orderId, toLines(held)));
  }

  private void publish(String type, UUID orderId, Object payload) {
    outbox.publish(InventoryEvents.TOPIC, "inventory." + type, orderId.toString(), payload);
  }

  private static boolean allHaveStatus(List<Reservation> held, ReservationStatus status) {
    return !held.isEmpty() && held.stream().allMatch(r -> r.getStatus() == status);
  }

  private static List<StockLine> toLines(List<Reservation> held) {
    return held.stream().map(r -> new StockLine(r.getProductId(), r.getQuantity())).toList();
  }
}
