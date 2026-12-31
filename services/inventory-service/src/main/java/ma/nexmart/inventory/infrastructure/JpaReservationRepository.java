package ma.nexmart.inventory.infrastructure;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import ma.nexmart.inventory.domain.Reservation;
import ma.nexmart.inventory.domain.ReservationRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JpaReservationRepository
    extends JpaRepository<Reservation, UUID>, ReservationRepository {

  @Override
  default void add(Reservation reservation) {
    save(reservation);
  }

  @Override
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT r FROM Reservation r WHERE r.orderId = :orderId ORDER BY r.productId")
  List<Reservation> lockByOrderId(@Param("orderId") UUID orderId);

  @Override
  @Query(
      """
      SELECT DISTINCT r.orderId FROM Reservation r
      WHERE r.status = ma.nexmart.inventory.domain.ReservationStatus.ACTIVE
        AND r.expiresAt <= :now
      """)
  List<UUID> findExpiredOrderIds(@Param("now") Instant now);
}
