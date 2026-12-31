package ma.nexmart.chassis.messaging;

import java.util.UUID;

/** Mémoire des messages déjà traités, écrite dans la même transaction que leur effet. */
public interface ProcessedMessages {

  /**
   * @return {@code true} la première fois, {@code false} si ce message a déjà été traité
   */
  boolean markProcessed(UUID messageId);
}
