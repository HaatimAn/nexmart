package ma.nexmart.inventory.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Unités d'un produit mises de côté pour une commande, jusqu'à une date limite (RG-03). */
@Entity
@Table(name = "reservations")
public class Reservation {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  private UUID orderId;
  private Long productId;
  private int quantity;

  @Enumerated(EnumType.STRING)
  private ReservationStatus status;

  private Instant expiresAt;

  protected Reservation() {} // pour JPA

  public Reservation(UUID orderId, Long productId, int quantity, Instant expiresAt) {
    this.orderId = orderId;
    this.productId = productId;
    this.quantity = quantity;
    this.expiresAt = expiresAt;
    this.status = ReservationStatus.ACTIVE;
  }

  public void markCommitted() {
    status = ReservationStatus.COMMITTED;
  }

  public void markReleased() {
    status = ReservationStatus.RELEASED;
  }

  public void markExpired() {
    status = ReservationStatus.EXPIRED;
  }

  public boolean isExpiredAt(Instant now) {
    return status == ReservationStatus.ACTIVE && !expiresAt.isAfter(now);
  }

  public UUID getOrderId() {
    return orderId;
  }

  public Long getProductId() {
    return productId;
  }

  public int getQuantity() {
    return quantity;
  }

  public ReservationStatus getStatus() {
    return status;
  }

  public Instant getExpiresAt() {
    return expiresAt;
  }
}
