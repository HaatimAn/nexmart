package ma.nexmart.order.infrastructure;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import ma.nexmart.order.application.SagaState;
import ma.nexmart.order.application.SagaStateRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JpaSagaStateRepository
    extends JpaRepository<SagaState, UUID>, SagaStateRepository {

  @Override
  default void add(SagaState state) {
    save(state);
  }

  @Override
  @Query(
      """
      SELECT s.orderId FROM SagaState s
      WHERE s.step <> ma.nexmart.order.application.SagaStep.DONE AND s.deadline <= :now
      ORDER BY s.deadline
      """)
  List<UUID> findOverdueOrderIds(@Param("now") Instant now);
}
