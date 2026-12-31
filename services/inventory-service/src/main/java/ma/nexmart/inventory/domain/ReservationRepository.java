package ma.nexmart.inventory.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ReservationRepository {

  void add(Reservation reservation);

  /** Réservations d'une commande, verrouillées et triées par produit (ordre fixe des verrous). */
  List<Reservation> lockByOrderId(UUID orderId);

  List<UUID> findExpiredOrderIds(Instant now);
}
