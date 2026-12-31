package ma.nexmart.order.application;

import java.time.Clock;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Cherche les commandes sans réponse dans le délai : aucune ne reste bloquée. */
@Component
class SagaWatchdog {

  private static final Logger log = LoggerFactory.getLogger(SagaWatchdog.class);

  private final SagaStateRepository sagas;
  private final OrderSagaOrchestrator orchestrator;
  private final Clock clock;

  SagaWatchdog(SagaStateRepository sagas, OrderSagaOrchestrator orchestrator, Clock clock) {
    this.sagas = sagas;
    this.orchestrator = orchestrator;
    this.clock = clock;
  }

  @Scheduled(fixedDelayString = "${nexmart.saga.check-interval:10s}")
  public void checkDeadlines() {
    for (UUID orderId : sagas.findOverdueOrderIds(clock.instant())) {
      try {
        orchestrator.onDeadline(orderId);
      } catch (OptimisticLockingFailureException e) {
        log.info("Commande {} modifiée au même moment, revue au prochain passage", orderId);
      }
    }
  }
}
