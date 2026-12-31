package ma.nexmart.chassis.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.util.List;
import java.util.stream.Stream;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activée par {@code nexmart.messaging.enabled=true} dans les services qui utilisent Kafka. */
@AutoConfiguration
@ConditionalOnProperty(name = "nexmart.messaging.enabled", havingValue = "true")
public class MessagingAutoConfiguration {

  private static final int PARTITIONS = 3;
  private static final String DLT_SUFFIX = ".DLT";

  @Bean
  @ConditionalOnMissingBean
  Clock clock() {
    return Clock.systemUTC();
  }

  /** Crée au démarrage les topics utilisés par le service, chacun avec son topic d'erreurs. */
  @Bean
  KafkaAdmin.NewTopics topics(@Value("${nexmart.messaging.topics}") List<String> names) {
    return new KafkaAdmin.NewTopics(
        names.stream()
            .flatMap(name -> Stream.of(name, name + DLT_SUFFIX))
            .map(name -> TopicBuilder.name(name).partitions(PARTITIONS).replicas(1).build())
            .toArray(NewTopic[]::new));
  }

  /** Trois nouveaux essais (1 s, 2 s, 4 s), puis le message part dans {@code <topic>.DLT}. */
  @Bean
  DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafka) {
    // Partition négative : Kafka choisit la partition à partir de la clé.
    var recoverer =
        new DeadLetterPublishingRecoverer(
            kafka, (record, error) -> new TopicPartition(record.topic() + DLT_SUFFIX, -1));
    var backOff = new ExponentialBackOffWithMaxRetries(3);
    backOff.setInitialInterval(1_000);
    backOff.setMultiplier(2.0);
    var handler = new DefaultErrorHandler(recoverer, backOff);
    handler.addNotRetryableExceptions(JsonProcessingException.class);
    return handler;
  }

  /** Outbox et mémoire des messages : inutiles à un service sans base SQL, comme le panier. */
  @Configuration(proxyBeanMethods = false)
  @ConditionalOnProperty(
      name = "nexmart.messaging.database",
      havingValue = "true",
      matchIfMissing = true)
  static class DatabaseConfiguration {

    @Bean
    Outbox outbox(JdbcClient jdbc, ObjectMapper json, Clock clock) {
      return new JdbcOutbox(jdbc, json, clock);
    }

    @Bean
    OutboxRelay outboxRelay(JdbcClient jdbc, KafkaTemplate<String, String> kafka) {
      return new OutboxRelay(jdbc, kafka);
    }

    @Bean
    ProcessedMessages processedMessages(JdbcClient jdbc) {
      return new JdbcProcessedMessages(jdbc);
    }
  }

  /** Coupée dans les tests d'intégration qui appellent eux-mêmes les tâches de fond. */
  @Configuration(proxyBeanMethods = false)
  @EnableScheduling
  @ConditionalOnProperty(
      name = "nexmart.scheduling.enabled",
      havingValue = "true",
      matchIfMissing = true)
  static class SchedulingConfiguration {}
}
