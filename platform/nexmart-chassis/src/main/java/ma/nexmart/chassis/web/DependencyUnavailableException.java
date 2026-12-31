package ma.nexmart.chassis.web;

/** Un service appelé en synchrone ne répond pas : réponse 503. */
public class DependencyUnavailableException extends RuntimeException {
  public DependencyUnavailableException(String dependency, Throwable cause) {
    super("Dépendance indisponible : " + dependency, cause);
  }
}
