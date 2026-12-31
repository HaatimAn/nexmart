package ma.nexmart.chassis.messaging;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

class JdbcProcessedMessages implements ProcessedMessages {

  private final JdbcClient jdbc;

  JdbcProcessedMessages(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public boolean markProcessed(UUID messageId) {
    return jdbc.sql(
                "INSERT INTO processed_messages (message_id) VALUES (:id) ON CONFLICT DO NOTHING")
            .param("id", messageId)
            .update()
        == 1;
  }
}
