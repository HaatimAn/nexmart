package ma.nexmart.chassis.web;

/** L'état actuel de la ressource interdit l'opération : réponse 409. */
public class ConflictException extends RuntimeException {
  public ConflictException(String message) {
    super(message);
  }
}
