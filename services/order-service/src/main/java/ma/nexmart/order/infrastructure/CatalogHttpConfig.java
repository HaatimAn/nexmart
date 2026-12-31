package ma.nexmart.order.infrastructure;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.web.client.RestClient;

/** Client HTTP du catalogue : order-service s'y présente en son nom, avec son propre jeton. */
@Configuration
class CatalogHttpConfig {

  @Bean
  OAuth2AuthorizedClientManager serviceTokenManager(
      ClientRegistrationRepository registrations, OAuth2AuthorizedClientService clients) {
    var manager =
        new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clients);
    manager.setAuthorizedClientProvider(
        OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());
    return manager;
  }

  /** Pire cas : 2 essais d'1 s et 200 ms de pause, donc un 503 en moins de 3 s. */
  @Bean
  RestClient catalogClient(
      RestClient.Builder builder,
      OAuth2AuthorizedClientManager manager,
      @Value("${nexmart.catalog.base-url}") String baseUrl) {
    var token = new OAuth2ClientHttpRequestInterceptor(manager);
    token.setClientRegistrationIdResolver(request -> "order-service");
    var timeouts = new SimpleClientHttpRequestFactory();
    timeouts.setConnectTimeout(Duration.ofMillis(500));
    timeouts.setReadTimeout(Duration.ofSeconds(1));
    return builder.baseUrl(baseUrl).requestFactory(timeouts).requestInterceptor(token).build();
  }
}
