package ma.nexmart.payment.infrastructure;

import java.util.UUID;
import ma.nexmart.payment.domain.Payment;
import ma.nexmart.payment.domain.PaymentRepository;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaPaymentRepository extends JpaRepository<Payment, UUID>, PaymentRepository {

  @Override
  default void add(Payment payment) {
    save(payment);
  }
}
