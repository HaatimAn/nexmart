package ma.nexmart.order.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SagaStateRepository {

  void add(SagaState state);

  Optional<SagaState> findById(UUID orderId);

  List<UUID> findOverdueOrderIds(Instant now);
}
