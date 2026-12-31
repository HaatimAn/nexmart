package ma.nexmart.chassis.web;

/** Requête bien formée mais refusée par une règle métier : réponse 422. */
public class BusinessRuleException extends RuntimeException {

  private final String code;

  public BusinessRuleException(String code, String message) {
    super(message);
    this.code = code;
  }

  public String code() {
    return code;
  }
}
