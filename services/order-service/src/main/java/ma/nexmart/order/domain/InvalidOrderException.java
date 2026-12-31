package ma.nexmart.order.domain;

import ma.nexmart.chassis.web.BusinessRuleException;

public class InvalidOrderException extends BusinessRuleException {
  public InvalidOrderException(String message) {
    super("invalid-order", message);
  }
}
