package ma.nexmart.notification.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import ma.nexmart.notification.domain.Notification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

class NotificationServiceTest {

  private final List<String> sent = new ArrayList<>();
  private final List<Notification> history = new ArrayList<>();
  private NotificationService service;

  @BeforeEach
  void setUp() {
    Set<UUID> seen = new HashSet<>();
    service =
        new NotificationService(
            new InMemoryNotifications(),
            (to, subject, text) -> sent.add(to + " : " + subject),
            seen::add,
            Clock.systemUTC());
  }

  @Test
  void a_message_received_twice_sends_one_email() {
    UUID messageId = UUID.randomUUID();
    service.orderConfirmed(messageId, notice("sara@example.ma", null));
    service.orderConfirmed(messageId, notice("sara@example.ma", null));

    assertThat(sent).containsExactly("sara@example.ma : Commande confirmée");
    assertThat(history).hasSize(1);
  }

  @Test
  void every_failure_reason_has_an_explanation() {
    for (String reason :
        List.of("OUT_OF_STOCK", "PAYMENT_DECLINED", "PAYMENT_TIMEOUT", "STOCK_TIMEOUT")) {
      service.orderFailed(UUID.randomUUID(), notice("sara@example.ma", reason));
    }

    assertThat(sent).hasSize(4);
  }

  @Test
  void a_missing_address_does_not_block_the_queue() {
    service.orderConfirmed(UUID.randomUUID(), notice(null, null));

    assertThat(sent).isEmpty();
  }

  private static OrderNotice notice(String email, String reason) {
    return new OrderNotice(UUID.randomUUID(), "client-1", email, reason);
  }

  private class InMemoryNotifications implements NotificationRepository {
    @Override
    public void add(Notification notification) {
      history.add(notification);
    }

    @Override
    public Page<Notification> findByCustomerIdOrderBySentAtDesc(String customerId, Pageable page) {
      return Page.empty();
    }
  }
}
