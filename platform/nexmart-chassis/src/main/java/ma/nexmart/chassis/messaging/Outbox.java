package ma.nexmart.chassis.messaging;

/** Enregistre un message dans la transaction en cours ; un relais l'enverra ensuite à Kafka. */
public interface Outbox {
  void publish(String topic, String type, String aggregateId, Object payload);
}
