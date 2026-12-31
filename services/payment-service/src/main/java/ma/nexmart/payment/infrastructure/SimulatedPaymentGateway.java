package ma.nexmart.payment.infrastructure;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import ma.nexmart.payment.application.PaymentGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Faux prestataire : tok_ok accepte, tok_slow accepte après un délai, tout le reste est refusé. */
@Component
class SimulatedPaymentGateway implements PaymentGateway {

  private static final Logger log = LoggerFactory.getLogger(SimulatedPaymentGateway.class);

  private final Duration slowDelay;

  SimulatedPaymentGateway(@Value("${nexmart.psp.slow-delay}") Duration slowDelay) {
    this.slowDelay = slowDelay;
  }

  @Override
  public Optional<String> authorize(UUID orderId, BigDecimal amount, String paymentToken) {
    return switch (paymentToken) {
      case "tok_ok" -> Optional.of(referenceFor(orderId));
      case "tok_slow" -> {
        pause();
        yield Optional.of(referenceFor(orderId));
      }
      default -> Optional.empty();
    };
  }

  @Override
  public void refund(String pspReference) {
    log.info("Remboursement simulé : {}", pspReference);
  }

  /** Même commande, même référence : le faux PSP est idempotent, comme un vrai. */
  private static String referenceFor(UUID orderId) {
    return "psp_" + orderId;
  }

  private void pause() {
    try {
      Thread.sleep(slowDelay);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Appel au PSP interrompu", e);
    }
  }
}
