package ma.nexmart.chassis.web;

import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Toutes les erreurs sortent au format RFC 9457. La classe mère gère déjà 400, 405, 415… */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  @ExceptionHandler(NotFoundException.class)
  ProblemDetail notFound(NotFoundException e) {
    return problem(HttpStatus.NOT_FOUND, "not-found", "Ressource introuvable", e.getMessage());
  }

  @ExceptionHandler(ConflictException.class)
  ProblemDetail conflict(ConflictException e) {
    return problem(HttpStatus.CONFLICT, "conflict", "Conflit d'état", e.getMessage());
  }

  @ExceptionHandler(OptimisticLockingFailureException.class)
  ProblemDetail concurrentUpdate(OptimisticLockingFailureException e) {
    return problem(
        HttpStatus.CONFLICT, "conflict", "Conflit d'état", "Modification simultanée, réessayez.");
  }

  @ExceptionHandler(BusinessRuleException.class)
  ProblemDetail businessRule(BusinessRuleException e) {
    return problem(
        HttpStatus.UNPROCESSABLE_ENTITY, e.code(), "Règle métier non respectée", e.getMessage());
  }

  @ExceptionHandler(DependencyUnavailableException.class)
  ProblemDetail unavailable(DependencyUnavailableException e) {
    log.warn("{}", e.getMessage(), e);
    return problem(
        HttpStatus.SERVICE_UNAVAILABLE,
        "dependency-unavailable",
        "Service momentanément indisponible",
        "Réessayez dans quelques instants.");
  }

  @ExceptionHandler(AccessDeniedException.class)
  ProblemDetail forbidden(AccessDeniedException e) {
    return problem(
        HttpStatus.FORBIDDEN, "forbidden", "Accès refusé", "Vous n'avez pas ce droit.");
  }

  /** Le détail technique reste dans les logs, jamais dans la réponse (OWASP A05). */
  @ExceptionHandler(Exception.class)
  ProblemDetail unexpected(Exception e) {
    log.error("Erreur inattendue", e);
    return problem(
        HttpStatus.INTERNAL_SERVER_ERROR,
        "internal",
        "Erreur interne",
        "Une erreur est survenue.");
  }

  private static ProblemDetail problem(
      HttpStatus status, String code, String title, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setType(URI.create("https://docs.nexmart.ma/errors/" + code));
    problem.setTitle(title);
    return problem;
  }
}
