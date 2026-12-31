package ma.nexmart.order.infrastructure;

import java.util.Optional;
import java.util.UUID;
import ma.nexmart.order.application.IdempotencyStore;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcIdempotencyStore implements IdempotencyStore {

  private final JdbcClient jdbc;

  JdbcIdempotencyStore(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public Optional<UUID> findOrderId(UUID key, String customerId) {
    return jdbc.sql(
            """
            SELECT order_id FROM idempotency_keys
            WHERE idempotency_key = :key AND customer_id = :customerId
            """)
        .param("key", key)
        .param("customerId", customerId)
        .query(UUID.class)
        .optional();
  }

  @Override
  public UUID claim(UUID key, String customerId, UUID orderId) {
    // Si une autre transaction insère la même clé, PostgreSQL attend sa fin avant de répondre.
    jdbc.sql(
            """
            INSERT INTO idempotency_keys (idempotency_key, customer_id, order_id)
            VALUES (:key, :customerId, :orderId)
            ON CONFLICT DO NOTHING
            """)
        .param("key", key)
        .param("customerId", customerId)
        .param("orderId", orderId)
        .update();
    return findOrderId(key, customerId).orElseThrow();
  }
}
