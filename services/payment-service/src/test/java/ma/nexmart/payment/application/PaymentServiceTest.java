package ma.nexmart.payment.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import ma.nexmart.payment.domain.Payment;
import ma.nexmart.payment.domain.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PaymentServiceTest {

  private static final BigDecimal AMOUNT = new BigDecimal("1200.00");

  private final UUID order = UUID.randomUUID();
  private final List<String> events = new ArrayList<>();
  private final CountingGateway gateway = new CountingGateway();
  private PaymentService service;

  @BeforeEach
  void setUp() {
    Set<UUID> seen = new HashSet<>();
    service =
        new PaymentService(
            new InMemoryPayments(),
            gateway,
            seen::add,
            (topic, type, aggregateId, payload) -> events.add(type),
            Clock.systemUTC());
  }

  @Test
  void authorizes_an_accepted_payment() {
    service.authorize(UUID.randomUUID(), order, AMOUNT, "tok_ok");

    assertThat(events).containsExactly("payment.PaymentAuthorized");
  }

  @Test
  void declines_a_refused_payment() {
    service.authorize(UUID.randomUUID(), order, AMOUNT, "tok_declined");

    assertThat(events).containsExactly("payment.PaymentDeclined");
  }

  @Test
  void a_message_received_twice_charges_once_and_answers_once() {
    UUID messageId = UUID.randomUUID();
    service.authorize(messageId, order, AMOUNT, "tok_ok");
    service.authorize(messageId, order, AMOUNT, "tok_ok");

    assertThat(gateway.authorizations).isEqualTo(1);
    assertThat(events).containsExactly("payment.PaymentAuthorized");
  }

  @Test
  void a_new_request_for_the_same_order_charges_once_but_answers_again() {
    service.authorize(UUID.randomUUID(), order, AMOUNT, "tok_ok");
    service.authorize(UUID.randomUUID(), order, AMOUNT, "tok_ok");

    assertThat(gateway.authorizations).isEqualTo(1);
    assertThat(events).containsExactly("payment.PaymentAuthorized", "payment.PaymentAuthorized");
  }

  @Test
  void refunds_only_once() {
    service.authorize(UUID.randomUUID(), order, AMOUNT, "tok_ok");
    service.refund(UUID.randomUUID(), order);
    service.refund(UUID.randomUUID(), order);

    assertThat(gateway.refunds).isEqualTo(1);
    assertThat(events).containsExactly("payment.PaymentAuthorized", "payment.PaymentRefunded");
  }

  @Test
  void never_refunds_a_declined_payment() {
    service.authorize(UUID.randomUUID(), order, AMOUNT, "tok_declined");
    service.refund(UUID.randomUUID(), order);

    assertThat(gateway.refunds).isEqualTo(0);
  }

  private static class CountingGateway implements PaymentGateway {
    private int authorizations;
    private int refunds;

    @Override
    public Optional<String> authorize(UUID orderId, BigDecimal amount, String paymentToken) {
      authorizations++;
      return "tok_ok".equals(paymentToken) ? Optional.of("psp_1") : Optional.empty();
    }

    @Override
    public void refund(String pspReference) {
      refunds++;
    }
  }

  private static class InMemoryPayments implements PaymentRepository {
    private final Map<UUID, Payment> byOrder = new HashMap<>();

    @Override
    public void add(Payment payment) {
      byOrder.put(payment.getOrderId(), payment);
    }

    @Override
    public Optional<Payment> findByOrderId(UUID orderId) {
      return Optional.ofNullable(byOrder.get(orderId));
    }
  }
}
