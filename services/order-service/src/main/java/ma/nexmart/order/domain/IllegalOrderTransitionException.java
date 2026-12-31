package ma.nexmart.order.domain;

import java.util.UUID;
import ma.nexmart.chassis.web.ConflictException;

public class IllegalOrderTransitionException extends ConflictException {
  public IllegalOrderTransitionException(UUID orderId, OrderStatus from, OrderStatus to) {
    super("La commande " + orderId + " est " + from + " et ne peut pas passer à " + to);
  }
}
