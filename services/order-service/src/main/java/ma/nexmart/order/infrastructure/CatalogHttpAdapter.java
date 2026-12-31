package ma.nexmart.order.infrastructure;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import ma.nexmart.chassis.web.DependencyUnavailableException;
import ma.nexmart.order.application.CatalogPort;
import ma.nexmart.order.domain.ProductSnapshot;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Seul appel synchrone du parcours, protégé par un délai, un réessai et un disjoncteur. */
@Component
class CatalogHttpAdapter implements CatalogPort {

  private final RestClient catalogClient;

  CatalogHttpAdapter(RestClient catalogClient) {
    this.catalogClient = catalogClient;
  }

  /** Le repli est sur Retry, l'annotation la plus externe : sinon il n'y aurait pas de réessai. */
  @Override
  @Retry(name = "catalog", fallbackMethod = "unavailable")
  @CircuitBreaker(name = "catalog")
  public Map<Long, ProductSnapshot> snapshot(Collection<Long> productIds) {
    List<PriceResponse> prices =
        catalogClient
            .get()
            .uri(
                uri ->
                    uri.path("/internal/v1/products/prices")
                        .queryParam("ids", productIds.toArray())
                        .build())
            .retrieve()
            .body(new ParameterizedTypeReference<List<PriceResponse>>() {});
    return prices.stream()
        .map(PriceResponse::toSnapshot)
        .collect(Collectors.toMap(ProductSnapshot::productId, product -> product));
  }

  /** Pas de prix inventé ni périmé pour de l'argent : on échoue vite et proprement (503). */
  @SuppressWarnings("unused") // appelée par Resilience4j
  private Map<Long, ProductSnapshot> unavailable(Collection<Long> productIds, Throwable cause) {
    throw new DependencyUnavailableException("catalog-service", cause);
  }

  record PriceResponse(Long productId, Long vendorId, String name, Money price) {
    ProductSnapshot toSnapshot() {
      return new ProductSnapshot(productId, vendorId, name, price.amount());
    }
  }

  record Money(BigDecimal amount, String currency) {}
}
