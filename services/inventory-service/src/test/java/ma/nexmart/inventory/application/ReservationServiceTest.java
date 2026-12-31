package ma.nexmart.inventory.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import ma.nexmart.inventory.domain.Reservation;
import ma.nexmart.inventory.domain.ReservationRepository;
import ma.nexmart.inventory.domain.StockItem;
import ma.nexmart.inventory.domain.StockRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Logique de réservation, sans Spring ni base. L'atomicité SQL est prouvée par FlashSaleIT. */
class ReservationServiceTest {

  private static final long TAPIS = 1L;
  private static final long THEIERE = 2L;

  private final UUID order = UUID.randomUUID();
  private final InMemoryStock stock = new InMemoryStock();
  private final InMemoryReservations reservations = new InMemoryReservations();
  private final List<String> events = new ArrayList<>();
  private final MovableClock clock = new MovableClock();
  private ReservationService service;

  @BeforeEach
  void setUp() {
    Set<UUID> seen = new HashSet<>();
    stock.put(TAPIS, 3);
    stock.put(THEIERE, 1);
    service =
        new ReservationService(
            stock,
            reservations,
            seen::add,
            (topic, type, aggregateId, payload) -> events.add(type),
            clock);
  }

  @Test
  void reserves_every_line() {
    reserve(new StockLine(THEIERE, 1), new StockLine(TAPIS, 2));

    assertThat(stock.available(TAPIS)).isEqualTo(1);
    assertThat(stock.available(THEIERE)).isEqualTo(0);
    assertThat(events).containsExactly("inventory.StockReserved");
  }

  @Test
  void reserves_nothing_when_one_line_is_missing() {
    reserve(new StockLine(TAPIS, 2), new StockLine(THEIERE, 5));

    assertThat(stock.available(TAPIS)).isEqualTo(3);
    assertThat(stock.available(THEIERE)).isEqualTo(1);
    assertThat(reservations.all).isEmpty();
    assertThat(events).containsExactly("inventory.StockReservationFailed");
  }

  @Test
  void ignores_a_message_received_twice() {
    UUID messageId = UUID.randomUUID();
    service.reserve(messageId, order, List.of(new StockLine(TAPIS, 1)));
    service.reserve(messageId, order, List.of(new StockLine(TAPIS, 1)));

    assertThat(stock.available(TAPIS)).isEqualTo(2);
    assertThat(events).containsExactly("inventory.StockReserved");
  }

  @Test
  void repeats_its_answer_when_the_saga_asks_again() {
    reserve(new StockLine(TAPIS, 1));
    reserve(new StockLine(TAPIS, 1));

    assertThat(stock.available(TAPIS)).isEqualTo(2);
    assertThat(events).containsExactly("inventory.StockReserved", "inventory.StockReserved");
  }

  @Test
  void release_gives_the_stock_back_only_once() {
    reserve(new StockLine(TAPIS, 2));
    service.release(UUID.randomUUID(), order);
    service.release(UUID.randomUUID(), order);

    assertThat(stock.available(TAPIS)).isEqualTo(3);
    assertThat(events).containsExactly("inventory.StockReserved", "inventory.StockReleased");
  }

  @Test
  void commit_removes_the_units_from_the_physical_stock() {
    reserve(new StockLine(TAPIS, 2));
    service.commit(UUID.randomUUID(), order);
    service.commit(UUID.randomUUID(), order);

    assertThat(stock.onHand(TAPIS)).isEqualTo(1);
    assertThat(stock.available(TAPIS)).isEqualTo(1);
  }

  @Test
  void a_reservation_expires_after_15_minutes_and_not_before() {
    reserve(new StockLine(TAPIS, 2));

    clock.advanceSeconds(14 * 60);
    service.expire(order);
    assertThat(stock.available(TAPIS)).isEqualTo(1);

    clock.advanceSeconds(60);
    service.expire(order);
    assertThat(stock.available(TAPIS)).isEqualTo(3);
  }

  @Test
  void a_late_commit_takes_the_stock_again_if_it_is_still_there() {
    reserve(new StockLine(TAPIS, 2));
    clock.advanceSeconds(15 * 60);
    service.expire(order);

    service.commit(UUID.randomUUID(), order);

    assertThat(stock.onHand(TAPIS)).isEqualTo(1);
    assertThat(stock.available(TAPIS)).isEqualTo(1);
  }

  @Test
  void a_late_commit_fails_when_someone_else_took_the_stock() {
    reserve(new StockLine(TAPIS, 3));
    clock.advanceSeconds(15 * 60);
    service.expire(order);
    service.reserve(UUID.randomUUID(), UUID.randomUUID(), List.of(new StockLine(TAPIS, 1)));
    events.clear();

    service.commit(UUID.randomUUID(), order);

    assertThat(stock.onHand(TAPIS)).isEqualTo(3);
    assertThat(stock.available(TAPIS)).isEqualTo(2);
    assertThat(events).containsExactly("inventory.StockCommitFailed");
  }

  private void reserve(StockLine... lines) {
    service.reserve(UUID.randomUUID(), order, List.of(lines));
  }

  /** Mêmes règles que les requêtes SQL de JpaStockRepository. */
  private static class InMemoryStock implements StockRepository {
    private final Map<Long, int[]> items = new HashMap<>(); // {onHand, reserved}

    void put(long productId, int onHand) {
      items.put(productId, new int[] {onHand, 0});
    }

    int onHand(long productId) {
      return items.get(productId)[0];
    }

    int available(long productId) {
      return items.get(productId)[0] - items.get(productId)[1];
    }

    @Override
    public Optional<StockItem> findByProductId(Long productId) {
      return Optional.empty();
    }

    @Override
    public int tryReserve(Long productId, int quantity) {
      if (available(productId) < quantity) {
        return 0;
      }
      items.get(productId)[1] += quantity;
      return 1;
    }

    @Override
    public int release(Long productId, int quantity) {
      items.get(productId)[1] -= quantity;
      return 1;
    }

    @Override
    public int commit(Long productId, int quantity) {
      items.get(productId)[0] -= quantity;
      items.get(productId)[1] -= quantity;
      return 1;
    }
  }

  private static class InMemoryReservations implements ReservationRepository {
    private final List<Reservation> all = new ArrayList<>();

    @Override
    public void add(Reservation reservation) {
      all.add(reservation);
    }

    @Override
    public List<Reservation> lockByOrderId(UUID orderId) {
      return all.stream()
          .filter(r -> r.getOrderId().equals(orderId))
          .sorted(Comparator.comparing(Reservation::getProductId))
          .toList();
    }

    @Override
    public List<UUID> findExpiredOrderIds(Instant now) {
      return all.stream()
          .filter(r -> r.isExpiredAt(now))
          .map(Reservation::getOrderId)
          .distinct()
          .toList();
    }
  }

  private static class MovableClock extends Clock {
    private Instant now = Instant.parse("2026-12-28T10:00:00Z");

    void advanceSeconds(long seconds) {
      now = now.plusSeconds(seconds);
    }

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
