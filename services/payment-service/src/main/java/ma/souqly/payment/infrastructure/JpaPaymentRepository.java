package ma.souqly.payment.infrastructure;

import java.util.UUID;
import ma.souqly.payment.domain.Payment;
import ma.souqly.payment.domain.PaymentRepository;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaPaymentRepository extends JpaRepository<Payment, UUID>, PaymentRepository {

  @Override
  default void add(Payment payment) {
    save(payment);
  }
}
