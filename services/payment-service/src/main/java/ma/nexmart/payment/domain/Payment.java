package ma.nexmart.payment.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payments")
public class Payment {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  private UUID orderId;
  private BigDecimal amount;

  @Enumerated(EnumType.STRING)
  private PaymentStatus status;

  private String pspReference;
  private Instant createdAt;

  protected Payment() {} // pour JPA

  private Payment(
      UUID orderId, BigDecimal amount, PaymentStatus status, String pspReference, Instant now) {
    this.orderId = orderId;
    this.amount = amount;
    this.status = status;
    this.pspReference = pspReference;
    this.createdAt = now;
  }

  public static Payment authorized(
      UUID orderId, BigDecimal amount, String pspReference, Instant now) {
    return new Payment(orderId, amount, PaymentStatus.AUTHORIZED, pspReference, now);
  }

  public static Payment declined(UUID orderId, BigDecimal amount, Instant now) {
    return new Payment(orderId, amount, PaymentStatus.DECLINED, null, now);
  }

  public void markRefunded() {
    status = PaymentStatus.REFUNDED;
  }

  public UUID getOrderId() {
    return orderId;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public PaymentStatus getStatus() {
    return status;
  }

  public String getPspReference() {
    return pspReference;
  }
}
