package ma.nexmart.chassis.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

/** Format commun de tous les messages Kafka. {@code eventId} sert à reconnaître un doublon. */
public record Envelope(
    UUID eventId,
    String type,
    int version,
    String aggregateId,
    Instant occurredAt,
    String correlationId,
    JsonNode payload) {}
