package ma.nexmart.gateway;

import java.security.Principal;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

/** Premier rempart : jeton valide et débit limité. Les rôles sont vérifiés par chaque service. */
@Configuration
@EnableWebFluxSecurity
class GatewaySecurityConfig {

  @Bean
  SecurityWebFilterChain gatewaySecurity(ServerHttpSecurity http) {
    return http.csrf(ServerHttpSecurity.CsrfSpec::disable) // pas de cookie de session
        .authorizeExchange(
            exchange ->
                exchange
                    .pathMatchers("/internal/**")
                    .denyAll()
                    .pathMatchers(HttpMethod.OPTIONS)
                    .permitAll()
                    .pathMatchers("/actuator/health/**")
                    .permitAll()
                    .pathMatchers(
                        HttpMethod.GET,
                        "/api/v1/products/**",
                        "/api/v1/categories/**",
                        "/api/v1/stock-items/**")
                    .permitAll()
                    .anyExchange()
                    .authenticated())
        .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
        .build();
  }

  /** Quota par utilisateur connecté, sinon par adresse IP. */
  @Bean
  KeyResolver userKeyResolver() {
    return exchange ->
        exchange
            .getPrincipal()
            .map(Principal::getName)
            .switchIfEmpty(
                Mono.justOrEmpty(exchange.getRequest().getRemoteAddress())
                    .map(address -> address.getAddress().getHostAddress()));
  }
}
