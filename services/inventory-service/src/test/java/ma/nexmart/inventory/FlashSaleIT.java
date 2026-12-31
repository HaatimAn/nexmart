package ma.nexmart.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import ma.nexmart.inventory.application.ReservationService;
import ma.nexmart.inventory.application.StockLine;
import ma.nexmart.inventory.domain.StockItem;
import ma.nexmart.inventory.infrastructure.JpaStockRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

/** Prouve RG-01 contre un vrai PostgreSQL : 500 commandes concurrentes pour 100 unités. */
@SpringBootTest(properties = "nexmart.scheduling.enabled=false")
@Testcontainers
class FlashSaleIT {

  private static final long PRODUCT = 42L;

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

  @Container @ServiceConnection
  static KafkaContainer kafka = new KafkaContainer("apache/kafka:3.8.1");

  @Autowired ReservationService reservations;
  @Autowired JpaStockRepository stock;
  @Autowired JdbcClient jdbc;

  @BeforeEach
  void resetStock() {
    jdbc.sql("TRUNCATE reservations, stock_items, outbox_events, processed_messages").update();
    stock.save(new StockItem(PRODUCT, 7L, "vendeur", 100));
  }

  @Test
  void never_sells_more_than_available_under_contention() {
    List<StockLine> oneUnit = List.of(new StockLine(PRODUCT, 1));

    try (ExecutorService pool = Executors.newFixedThreadPool(32)) {
      for (int i = 0; i < 500; i++) {
        pool.submit(() -> reservations.reserve(UUID.randomUUID(), UUID.randomUUID(), oneUnit));
      }
    } // close() attend la fin de toutes les tâches

    assertThat(countEvents("inventory.StockReserved")).isEqualTo(100);
    assertThat(countEvents("inventory.StockReservationFailed")).isEqualTo(400);
    StockItem item = stock.findByProductId(PRODUCT).orElseThrow();
    assertThat(item.getReserved()).isEqualTo(100);
    assertThat(item.available()).isZero();
  }

  @Test
  void a_message_delivered_twice_reserves_once() {
    UUID messageId = UUID.randomUUID();
    UUID orderId = UUID.randomUUID();
    List<StockLine> lines = List.of(new StockLine(PRODUCT, 2));

    reservations.reserve(messageId, orderId, lines);
    reservations.reserve(messageId, orderId, lines);

    assertThat(stock.findByProductId(PRODUCT).orElseThrow().getReserved()).isEqualTo(2);
    assertThat(countEvents("inventory.StockReserved")).isEqualTo(1);
  }

  private long countEvents(String type) {
    return jdbc.sql("SELECT count(*) FROM outbox_events WHERE type = :type")
        .param("type", type)
        .query(Long.class)
        .single();
  }
}
