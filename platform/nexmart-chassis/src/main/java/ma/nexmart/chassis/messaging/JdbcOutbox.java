package ma.nexmart.chassis.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

class JdbcOutbox implements Outbox {

  private final JdbcClient jdbc;
  private final ObjectMapper json;
  private final Clock clock;

  JdbcOutbox(JdbcClient jdbc, ObjectMapper json, Clock clock) {
    this.jdbc = jdbc;
    this.json = json;
    this.clock = clock;
  }

  /** MANDATORY : écrire dans l'outbox hors d'une transaction métier est une erreur de programmation. */
  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void publish(String topic, String type, String aggregateId, Object payload) {
    UUID eventId = UUID.randomUUID();
    Envelope envelope =
        new Envelope(
            eventId, type, 1, aggregateId, clock.instant(), aggregateId, json.valueToTree(payload));
    jdbc.sql(
            """
            INSERT INTO outbox_events (id, aggregate_id, topic, type, payload)
            VALUES (:id, :aggregateId, :topic, :type, CAST(:payload AS jsonb))
            """)
        .param("id", eventId)
        .param("aggregateId", aggregateId)
        .param("topic", topic)
        .param("type", type)
        .param("payload", toJson(envelope))
        .update();
  }

  private String toJson(Envelope envelope) {
    try {
      return json.writeValueAsString(envelope);
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("Message non sérialisable : " + envelope.type(), e);
    }
  }
}
