package ma.nexmart.payment.application;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

/** Prestataire de paiement. {@code orderId} lui sert de clé d'idempotence. */
public interface PaymentGateway {

  /**
   * @return la référence de l'autorisation, ou vide si le paiement est refusé
   */
  Optional<String> authorize(UUID orderId, BigDecimal amount, String paymentToken);

  void refund(String pspReference);
}
