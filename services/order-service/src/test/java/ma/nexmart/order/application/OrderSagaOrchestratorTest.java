package ma.nexmart.order.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import ma.nexmart.order.domain.Customer;
import ma.nexmart.order.domain.Order;
import ma.nexmart.order.domain.OrderLine;
import ma.nexmart.order.domain.OrderRepository;
import ma.nexmart.order.domain.OrderStatus;
import ma.nexmart.order.domain.ProductSnapshot;
import ma.nexmart.order.domain.ShippingAddress;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tous les chemins de la saga, sans Spring ni Kafka : on observe les messages envoyés. */
class OrderSagaOrchestratorTest {

  private final List<String> sent = new ArrayList<>();
  private final Map<UUID, Order> orders = new HashMap<>();
  private final Map<UUID, SagaState> sagas = new HashMap<>();
  private Instant now = Instant.parse("2026-12-28T10:00:00Z");
  private OrderSagaOrchestrator saga;
  private Order order;

  @BeforeEach
  void startASaga() {
    Set<UUID> seen = new HashSet<>();
    saga =
        new OrderSagaOrchestrator(
            new InMemoryOrders(),
            new InMemorySagas(),
            seen::add,
            (topic, type, aggregateId, payload) -> sent.add(type),
            new SagaProperties(Duration.ofMinutes(2), 3),
            new TestClock());
    var snapshot = new ProductSnapshot(1L, 7L, "Tapis", new BigDecimal("1200.00"));
    order =
        Order.place(
            new Customer("client-1", "sara@example.ma"),
            List.of(new OrderLine(snapshot, 1)),
            new ShippingAddress("Sara Test", "1 rue A", "Oujda", "60000", "+212600000000"));
    orders.put(order.getId(), order);
    saga.start(order, "tok_ok");
  }

  @Test
  void confirms_a_paid_order() {
    saga.onStockReserved(newMessage(), order.getId());
    saga.onPaymentAuthorized(newMessage(), order.getId());

    assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
    assertThat(sent)
        .containsExactly(
            "order.ReserveStock",
            "order.AuthorizePayment",
            "order.CommitStock",
            "order.OrderConfirmed");
  }

  @Test
  void rejects_without_asking_for_payment_when_stock_is_missing() {
    saga.onStockReservationFailed(newMessage(), order.getId());

    assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
    assertThat(order.getFailureReason()).isEqualTo("OUT_OF_STOCK");
    assertThat(sent).containsExactly("order.ReserveStock", "order.OrderRejected");
  }

  @Test
  void releases_the_stock_when_payment_is_declined() {
    saga.onStockReserved(newMessage(), order.getId());
    sent.clear();
    saga.onPaymentDeclined(newMessage(), order.getId());

    assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    assertThat(order.getFailureReason()).isEqualTo("PAYMENT_DECLINED");
    assertThat(sent).containsExactly("order.ReleaseStock", "order.OrderCancelled");
  }

  @Test
  void a_reply_received_twice_has_one_effect() {
    UUID stockReply = newMessage();
    saga.onStockReserved(stockReply, order.getId());
    saga.onStockReserved(stockReply, order.getId());

    assertThat(sent).containsExactly("order.ReserveStock", "order.AuthorizePayment");
  }

  @Test
  void a_repeated_answer_with_a_new_id_does_not_pay_twice() {
    saga.onStockReserved(newMessage(), order.getId());
    saga.onStockReserved(newMessage(), order.getId());

    assertThat(sent).containsExactly("order.ReserveStock", "order.AuthorizePayment");
  }

  @Test
  void asks_again_three_times_then_gives_up_on_payment() {
    saga.onStockReserved(newMessage(), order.getId());
    sent.clear();

    for (int i = 0; i < 4; i++) {
      waitForDeadline();
    }

    assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    assertThat(order.getFailureReason()).isEqualTo("PAYMENT_TIMEOUT");
    assertThat(sent)
        .containsExactly(
            "order.AuthorizePayment",
            "order.AuthorizePayment",
            "order.AuthorizePayment",
            "order.ReleaseStock",
            "order.OrderCancelled");
  }

  @Test
  void does_nothing_before_the_deadline() {
    now = now.plus(Duration.ofSeconds(119));
    saga.onDeadline(order.getId());

    assertThat(sent).containsExactly("order.ReserveStock");
  }

  @Test
  void refunds_a_payment_that_arrives_after_the_cancellation() {
    saga.onStockReserved(newMessage(), order.getId());
    for (int i = 0; i < 4; i++) {
      waitForDeadline();
    }
    sent.clear();

    saga.onPaymentAuthorized(newMessage(), order.getId());

    assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    assertThat(sent).containsExactly("order.RefundPayment");
  }

  @Test
  void gives_back_stock_reserved_after_the_rejection() {
    for (int i = 0; i < 4; i++) {
      waitForDeadline();
    }
    assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
    sent.clear();

    saga.onStockReserved(newMessage(), order.getId());

    assertThat(sent).containsExactly("order.ReleaseStock");
  }

  @Test
  void cancels_and_refunds_when_the_stock_is_gone_after_payment() {
    saga.onStockReserved(newMessage(), order.getId());
    saga.onPaymentAuthorized(newMessage(), order.getId());
    sent.clear();

    saga.onStockCommitFailed(newMessage(), order.getId());

    assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    assertThat(sent).containsExactly("order.RefundPayment", "order.OrderCancelled");
  }

  private void waitForDeadline() {
    now = now.plus(Duration.ofMinutes(2));
    saga.onDeadline(order.getId());
  }

  private static UUID newMessage() {
    return UUID.randomUUID();
  }

  private class InMemoryOrders implements OrderRepository {
    @Override
    public void add(Order newOrder) {
      orders.put(newOrder.getId(), newOrder);
    }

    @Override
    public Optional<Order> findById(UUID id) {
      return Optional.ofNullable(orders.get(id));
    }

    @Override
    public Optional<Order> findByIdAndCustomerId(UUID id, String customerId) {
      return findById(id).filter(o -> o.getCustomerId().equals(customerId));
    }
  }

  private class InMemorySagas implements SagaStateRepository {
    @Override
    public void add(SagaState state) {
      sagas.put(state.getOrderId(), state);
    }

    @Override
    public Optional<SagaState> findById(UUID orderId) {
      return Optional.ofNullable(sagas.get(orderId));
    }

    @Override
    public List<UUID> findOverdueOrderIds(Instant at) {
      return List.of();
    }
  }

  private class TestClock extends Clock {
    @Override
    public Instant instant() {
      return now;
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }
  }
}
