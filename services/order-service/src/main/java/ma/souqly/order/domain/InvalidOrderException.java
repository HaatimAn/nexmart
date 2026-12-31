package ma.souqly.order.domain;

import ma.souqly.chassis.web.BusinessRuleException;

public class InvalidOrderException extends BusinessRuleException {
  public InvalidOrderException(String message) {
    super("invalid-order", message);
  }
}
