package ma.nexmart.notification.application;

import java.time.Clock;
import java.util.UUID;
import ma.nexmart.chassis.messaging.ProcessedMessages;
import ma.nexmart.notification.domain.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

  private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

  private final NotificationRepository notifications;
  private final EmailSender emails;
  private final ProcessedMessages processedMessages;
  private final Clock clock;

  public NotificationService(
      NotificationRepository notifications,
      EmailSender emails,
      ProcessedMessages processedMessages,
      Clock clock) {
    this.notifications = notifications;
    this.emails = emails;
    this.processedMessages = processedMessages;
    this.clock = clock;
  }

  /**
   * Si le serveur SMTP échoue, la transaction est annulée et Kafka représente le message. Un e-mail
   * peut donc, rarement, partir deux fois ; il n'est jamais oublié.
   */
  @Transactional
  public void orderConfirmed(UUID messageId, OrderNotice notice) {
    send(
        messageId,
        notice,
        "Commande confirmée",
        "Votre paiement est accepté et vos articles sont réservés.");
  }

  /** Commande annulée ou rejetée : dans les deux cas, le client ne paie rien. */
  @Transactional
  public void orderFailed(UUID messageId, OrderNotice notice) {
    send(messageId, notice, "Commande annulée", explain(notice.reason()));
  }

  private void send(UUID messageId, OrderNotice notice, String subject, String explanation) {
    if (!processedMessages.markProcessed(messageId)) {
      return;
    }
    if (notice.customerEmail() == null) {
      log.warn("Commande {} sans adresse e-mail, aucun envoi", notice.orderId());
      return;
    }
    emails.send(
        notice.customerEmail(),
        subject,
        "Commande " + notice.orderId() + "\n\n" + explanation + "\n\nL'équipe NexMart");
    notifications.add(
        new Notification(notice.customerId(), notice.orderId(), subject, clock.instant()));
  }

  private static String explain(String reason) {
    return switch (reason) {
      case "OUT_OF_STOCK" ->
          "Un article n'est plus disponible. Si vous aviez payé, vous êtes remboursé.";
      case "PAYMENT_DECLINED" -> "Votre paiement a été refusé. Vous n'avez pas été débité.";
      default -> "Le traitement a pris trop de temps. Tout paiement reçu est remboursé.";
    };
  }
}
