package ma.nexmart.chassis.web;

/** Ressource absente, ou appartenant à quelqu'un d'autre : réponse 404 dans les deux cas. */
public class NotFoundException extends RuntimeException {
  public NotFoundException(String message) {
    super(message);
  }
}
