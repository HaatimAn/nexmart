package ma.nexmart.notification.application;

import java.util.UUID;

/** Ce qu'un événement de commande apprend au service. {@code reason} est absent d'un succès. */
public record OrderNotice(UUID orderId, String customerId, String customerEmail, String reason) {}
