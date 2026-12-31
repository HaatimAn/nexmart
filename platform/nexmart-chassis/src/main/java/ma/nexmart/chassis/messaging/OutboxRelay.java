package ma.nexmart.chassis.messaging;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

/** Envoie à Kafka les messages en attente. Garantie : au moins une fois, donc doublons possibles. */
class OutboxRelay {

  private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);
  private static final int BATCH_SIZE = 100;

  private final JdbcClient jdbc;
  private final KafkaTemplate<String, String> kafka;

  OutboxRelay(JdbcClient jdbc, KafkaTemplate<String, String> kafka) {
    this.jdbc = jdbc;
    this.kafka = kafka;
  }

  @Scheduled(fixedDelayString = "${nexmart.outbox.poll-interval:500ms}")
  @Transactional
  public void publishPending() {
    for (PendingMessage message : lockNextBatch()) {
      if (!send(message)) {
        return; // on garde l'ordre : la suite partira au prochain passage
      }
      jdbc.sql("UPDATE outbox_events SET published_at = now() WHERE id = :id")
          .param("id", message.id())
          .update();
    }
  }

  @Scheduled(cron = "${nexmart.outbox.purge-cron:0 0 3 * * *}")
  @Transactional
  public void purge() {
    jdbc.sql("DELETE FROM outbox_events WHERE published_at < now() - INTERVAL '7 days'").update();
    jdbc.sql("DELETE FROM processed_messages WHERE processed_at < now() - INTERVAL '7 days'")
        .update();
  }

  private List<PendingMessage> lockNextBatch() {
    return jdbc.sql(
            """
            SELECT id, topic, aggregate_id, payload
            FROM outbox_events
            WHERE published_at IS NULL
            ORDER BY seq
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """)
        .param("limit", BATCH_SIZE)
        .query(
            (rs, rowNum) ->
                new PendingMessage(
                    rs.getObject("id", UUID.class),
                    rs.getString("topic"),
                    rs.getString("aggregate_id"),
                    rs.getString("payload")))
        .list();
  }

  private boolean send(PendingMessage message) {
    try {
      kafka
          .send(message.topic(), message.aggregateId(), message.payload())
          .get(5, TimeUnit.SECONDS);
      return true;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return false;
    } catch (ExecutionException | TimeoutException | KafkaException e) {
      log.warn("Publication différée du message {}", message.id(), e);
      return false;
    }
  }

  private record PendingMessage(UUID id, String topic, String aggregateId, String payload) {}
}
