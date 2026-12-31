package ma.nexmart.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import ma.nexmart.order.application.CatalogPort;
import ma.nexmart.order.application.PlaceOrderCommand;
import ma.nexmart.order.application.PlaceOrderCommand.Item;
import ma.nexmart.order.application.PlaceOrderUseCase;
import ma.nexmart.order.domain.Customer;
import ma.nexmart.order.domain.OrderRepository;
import ma.nexmart.order.domain.OrderStatus;
import ma.nexmart.order.domain.ProductSnapshot;
import ma.nexmart.order.domain.ShippingAddress;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

/** order-service complet avec PostgreSQL et Kafka ; le test joue le rôle du stock et du PSP. */
@SpringBootTest
@Testcontainers
class OrderSagaIT {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

  @Container @ServiceConnection
  static KafkaContainer kafka = new KafkaContainer("apache/kafka:3.8.1");

  @Autowired PlaceOrderUseCase placeOrder;
  @Autowired OrderRepository orders;
  @Autowired KafkaTemplate<String, String> template;
  @Autowired JdbcClient jdbc;
  @MockitoBean CatalogPort catalog;

  @BeforeEach
  void stubCatalog() {
    when(catalog.snapshot(any()))
        .thenReturn(
            Map.of(1L, new ProductSnapshot(1L, 7L, "Tapis", new BigDecimal("1200.00"))));
  }

  @Test
  void confirms_an_order_even_when_a_reply_is_delivered_twice() {
    UUID orderId = placeOrder.place(command(UUID.randomUUID())).getId();

    String stockReply = reply("inventory.StockReserved", orderId);
    template.send("inventory.events.v1", orderId.toString(), stockReply);
    template.send("inventory.events.v1", orderId.toString(), stockReply);
    awaitStatus(orderId, OrderStatus.STOCK_RESERVED);
    template.send(
        "payment.events.v1", orderId.toString(), reply("payment.PaymentAuthorized", orderId));
    awaitStatus(orderId, OrderStatus.CONFIRMED);

    assertThat(countMessages("order.AuthorizePayment", orderId)).isEqualTo(1);
    assertThat(countMessages("order.CommitStock", orderId)).isEqualTo(1);
    // Le relais a bien tout envoyé à Kafka.
    await()
        .atMost(Duration.ofSeconds(10))
        .untilAsserted(() -> assertThat(countUnpublished(orderId)).isZero());
  }

  @Test
  void ten_simultaneous_clicks_create_one_order() throws Exception {
    PlaceOrderCommand command = command(UUID.randomUUID());
    Callable<UUID> click = () -> placeOrder.place(command).getId();

    List<Future<UUID>> answers;
    try (ExecutorService pool = Executors.newFixedThreadPool(10)) {
      answers = pool.invokeAll(Collections.nCopies(10, click));
    }

    UUID first = answers.getFirst().get();
    for (Future<UUID> answer : answers) {
      assertThat(answer.get()).isEqualTo(first);
    }
    assertThat(countMessages("order.ReserveStock", first)).isEqualTo(1);
  }

  private void awaitStatus(UUID orderId, OrderStatus expected) {
    await()
        .atMost(Duration.ofSeconds(20))
        .untilAsserted(
            () ->
                assertThat(orders.findById(orderId).orElseThrow().getStatus())
                    .isEqualTo(expected));
  }

  private long countMessages(String type, UUID orderId) {
    return jdbc.sql("SELECT count(*) FROM outbox_events WHERE type = :type AND aggregate_id = :id")
        .param("type", type)
        .param("id", orderId.toString())
        .query(Long.class)
        .single();
  }

  private long countUnpublished(UUID orderId) {
    return jdbc.sql(
            "SELECT count(*) FROM outbox_events WHERE published_at IS NULL AND aggregate_id = :id")
        .param("id", orderId.toString())
        .query(Long.class)
        .single();
  }

  private static PlaceOrderCommand command(UUID idempotencyKey) {
    return new PlaceOrderCommand(
        idempotencyKey,
        new Customer("client-1", "sara@example.ma"),
        List.of(new Item(1L, 1)),
        "tok_ok",
        new ShippingAddress("Sara Test", "1 rue A", "Oujda", "60000", "+212600000000"));
  }

  private static String reply(String type, UUID orderId) {
    return """
        {"eventId":"%s","type":"%s","version":1,"aggregateId":"%s",
         "occurredAt":"2026-12-28T10:00:00Z","correlationId":"%s","payload":{"orderId":"%s"}}
        """
        .formatted(UUID.randomUUID(), type, orderId, orderId, orderId);
  }
}
