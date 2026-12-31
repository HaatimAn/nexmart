package ma.souqly.payment.domain;

import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository {

  void add(Payment payment);

  Optional<Payment> findByOrderId(UUID orderId);
}
