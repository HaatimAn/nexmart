package ma.nexmart.inventory.application;

import java.time.Clock;
import ma.nexmart.inventory.domain.ReservationRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Filet de sécurité : rend le stock des commandes qui n'ont jamais abouti. */
@Component
class ReservationExpiryJob {

  private final ReservationRepository reservations;
  private final ReservationService service;
  private final Clock clock;

  ReservationExpiryJob(
      ReservationRepository reservations, ReservationService service, Clock clock) {
    this.reservations = reservations;
    this.service = service;
    this.clock = clock;
  }

  @Scheduled(fixedDelayString = "${nexmart.expiry.interval:30s}")
  public void expireOverdue() {
    reservations.findExpiredOrderIds(clock.instant()).forEach(service::expire);
  }
}
