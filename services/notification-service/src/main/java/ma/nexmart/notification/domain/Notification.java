package ma.nexmart.notification.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications")
public class Notification {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  private String customerId;
  private UUID orderId;
  private String subject;
  private Instant sentAt;

  protected Notification() {} // pour JPA

  public Notification(String customerId, UUID orderId, String subject, Instant sentAt) {
    this.customerId = customerId;
    this.orderId = orderId;
    this.subject = subject;
    this.sentAt = sentAt;
  }

  public UUID getOrderId() {
    return orderId;
  }

  public String getSubject() {
    return subject;
  }

  public Instant getSentAt() {
    return sentAt;
  }
}
