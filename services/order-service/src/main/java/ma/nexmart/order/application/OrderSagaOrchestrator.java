package ma.nexmart.order.application;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import ma.nexmart.chassis.messaging.Outbox;
import ma.nexmart.chassis.messaging.ProcessedMessages;
import ma.nexmart.chassis.web.NotFoundException;
import ma.nexmart.order.application.SagaMessages.AuthorizePayment;
import ma.nexmart.order.application.SagaMessages.CommitStock;
import ma.nexmart.order.application.SagaMessages.Money;
import ma.nexmart.order.application.SagaMessages.OrderConfirmed;
import ma.nexmart.order.application.SagaMessages.OrderFailed;
import ma.nexmart.order.application.SagaMessages.RefundPayment;
import ma.nexmart.order.application.SagaMessages.ReleaseStock;
import ma.nexmart.order.application.SagaMessages.ReserveStock;
import ma.nexmart.order.domain.Order;
import ma.nexmart.order.domain.OrderRepository;
import ma.nexmart.order.domain.OrderStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pilote une commande : stock, puis paiement, puis confirmation.
 *
 * <p>Chaque méthode est une transaction locale : l'état de la commande, celui de la saga et le
 * message suivant (outbox) sont enregistrés ensemble. Une réponse arrivée trop tard est compensée.
 */
@Service
public class OrderSagaOrchestrator {

  private final OrderRepository orders;
  private final SagaStateRepository sagas;
  private final ProcessedMessages processedMessages;
  private final Outbox outbox;
  private final SagaProperties properties;
  private final Clock clock;

  public OrderSagaOrchestrator(
      OrderRepository orders,
      SagaStateRepository sagas,
      ProcessedMessages processedMessages,
      Outbox outbox,
      SagaProperties properties,
      Clock clock) {
    this.orders = orders;
    this.sagas = sagas;
    this.processedMessages = processedMessages;
    this.outbox = outbox;
    this.properties = properties;
    this.clock = clock;
  }

  /** Étape 1 : demander la réservation du stock. */
  @Transactional
  public void start(Order order, String paymentToken) {
    sagas.add(new SagaState(order.getId(), paymentToken, nextDeadline()));
    sendReserveStock(order);
  }

  /** Étape 2 : le stock est réservé, demander le paiement. */
  @Transactional
  public void onStockReserved(UUID messageId, UUID orderId) {
    if (!processedMessages.markProcessed(messageId)) {
      return;
    }
    Order order = order(orderId);
    switch (order.getStatus()) {
      case PENDING -> {
        SagaState saga = saga(orderId);
        order.markStockReserved();
        saga.awaitPayment(nextDeadline());
        sendAuthorizePayment(order, saga);
      }
      case REJECTED, CANCELLED -> sendReleaseStock(orderId); // réponse tardive : on rend le stock
      default -> {} // réponse répétée après une relance : rien à faire
    }
  }

  /** Échec à l'étape 1 : rien n'est réservé, aucun paiement n'est demandé. */
  @Transactional
  public void onStockReservationFailed(UUID messageId, UUID orderId) {
    if (!processedMessages.markProcessed(messageId)) {
      return;
    }
    Order order = order(orderId);
    if (order.getStatus() == OrderStatus.PENDING) {
      order.reject("OUT_OF_STOCK");
      saga(orderId).finish();
      publishFailure(order, "OrderRejected");
    }
  }

  /** Étape 3 : le paiement est accepté, confirmer la commande. */
  @Transactional
  public void onPaymentAuthorized(UUID messageId, UUID orderId) {
    if (!processedMessages.markProcessed(messageId)) {
      return;
    }
    Order order = order(orderId);
    switch (order.getStatus()) {
      case STOCK_RESERVED -> {
        order.confirm();
        saga(orderId).finish();
        send(SagaMessages.INVENTORY_COMMANDS, "CommitStock", orderId, new CommitStock(orderId));
        send(
            SagaMessages.ORDER_EVENTS,
            "OrderConfirmed",
            orderId,
            new OrderConfirmed(
                orderId,
                order.getCustomerId(),
                order.getCustomerEmail(),
                Money.mad(order.getTotalAmount())));
      }
      case CANCELLED -> sendRefundPayment(orderId); // payée après l'annulation : on rembourse
      default -> {}
    }
  }

  /** Échec à l'étape 2 : compenser en rendant le stock. */
  @Transactional
  public void onPaymentDeclined(UUID messageId, UUID orderId) {
    if (!processedMessages.markProcessed(messageId)) {
      return;
    }
    Order order = order(orderId);
    if (order.getStatus() == OrderStatus.STOCK_RESERVED) {
      cancelAndReleaseStock(order, "PAYMENT_DECLINED");
    }
  }

  /** La réservation a expiré et le stock est parti entre-temps : annuler et rembourser. */
  @Transactional
  public void onStockCommitFailed(UUID messageId, UUID orderId) {
    if (!processedMessages.markProcessed(messageId)) {
      return;
    }
    Order order = order(orderId);
    if (order.getStatus() == OrderStatus.CONFIRMED) {
      order.cancel("OUT_OF_STOCK");
      sendRefundPayment(orderId);
      publishFailure(order, "OrderCancelled");
    }
  }

  /** Aucune réponse à temps : relancer, puis abandonner proprement. */
  @Transactional
  public void onDeadline(UUID orderId) {
    SagaState saga = saga(orderId);
    if (!saga.isOverdueAt(clock.instant())) {
      return; // une réponse est arrivée entre-temps
    }
    Order order = order(orderId);
    boolean canRetry = saga.getAttempts() < properties.maxRetries();
    if (canRetry) {
      saga.retry(nextDeadline());
    }
    if (saga.getStep() == SagaStep.AWAITING_STOCK) {
      if (canRetry) {
        sendReserveStock(order);
      } else {
        order.reject("STOCK_TIMEOUT");
        saga.finish();
        sendReleaseStock(orderId);
        publishFailure(order, "OrderRejected");
      }
    } else {
      if (canRetry) {
        sendAuthorizePayment(order, saga);
      } else {
        cancelAndReleaseStock(order, "PAYMENT_TIMEOUT");
      }
    }
  }

  private void cancelAndReleaseStock(Order order, String reason) {
    order.cancel(reason);
    saga(order.getId()).finish();
    sendReleaseStock(order.getId());
    publishFailure(order, "OrderCancelled");
  }

  private void sendReserveStock(Order order) {
    send(
        SagaMessages.INVENTORY_COMMANDS, "ReserveStock", order.getId(), ReserveStock.of(order));
  }

  private void sendReleaseStock(UUID orderId) {
    send(SagaMessages.INVENTORY_COMMANDS, "ReleaseStock", orderId, new ReleaseStock(orderId));
  }

  private void sendAuthorizePayment(Order order, SagaState saga) {
    send(
        SagaMessages.PAYMENT_COMMANDS,
        "AuthorizePayment",
        order.getId(),
        new AuthorizePayment(
            order.getId(), Money.mad(order.getTotalAmount()), saga.getPaymentToken()));
  }

  private void sendRefundPayment(UUID orderId) {
    send(SagaMessages.PAYMENT_COMMANDS, "RefundPayment", orderId, new RefundPayment(orderId));
  }

  private void publishFailure(Order order, String type) {
    send(
        SagaMessages.ORDER_EVENTS,
        type,
        order.getId(),
        new OrderFailed(
            order.getId(),
            order.getCustomerId(),
            order.getCustomerEmail(),
            order.getFailureReason()));
  }

  private void send(String topic, String type, UUID orderId, Object payload) {
    outbox.publish(topic, "order." + type, orderId.toString(), payload);
  }

  private Instant nextDeadline() {
    return clock.instant().plus(properties.replyTimeout());
  }

  private Order order(UUID orderId) {
    return orders
        .findById(orderId)
        .orElseThrow(() -> new NotFoundException("Commande inconnue : " + orderId));
  }

  private SagaState saga(UUID orderId) {
    return sagas
        .findById(orderId)
        .orElseThrow(() -> new NotFoundException("Saga inconnue : " + orderId));
  }
}
