package ma.nexmart.order.application;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/** Où en est la saga d'une commande. En base, donc elle survit à un redémarrage du service. */
@Entity
@Table(name = "saga_state")
public class SagaState {

  @Id private UUID orderId;

  @Enumerated(EnumType.STRING)
  private SagaStep step;

  private Instant deadline;
  private int attempts;
  private String paymentToken;
  @Version private Long version;

  protected SagaState() {} // pour JPA

  SagaState(UUID orderId, String paymentToken, Instant deadline) {
    this.orderId = orderId;
    this.paymentToken = paymentToken;
    this.step = SagaStep.AWAITING_STOCK;
    this.deadline = deadline;
  }

  void awaitPayment(Instant newDeadline) {
    step = SagaStep.AWAITING_PAYMENT;
    deadline = newDeadline;
    attempts = 0;
  }

  void retry(Instant newDeadline) {
    attempts++;
    deadline = newDeadline;
  }

  void finish() {
    step = SagaStep.DONE;
    paymentToken = null; // plus utile, donc plus conservé
  }

  boolean isOverdueAt(Instant now) {
    return step != SagaStep.DONE && !deadline.isAfter(now);
  }

  public UUID getOrderId() {
    return orderId;
  }

  public SagaStep getStep() {
    return step;
  }

  public int getAttempts() {
    return attempts;
  }

  public String getPaymentToken() {
    return paymentToken;
  }
}
