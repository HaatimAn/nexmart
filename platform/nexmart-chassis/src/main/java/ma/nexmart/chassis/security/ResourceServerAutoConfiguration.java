package ma.nexmart.chassis.security;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Chaque service vérifie lui-même le jeton : contourner la passerelle ne donne aucun droit.
 *
 * <p>Déclarée avant la configuration de Spring Boot, qui se retire quand cette chaîne existe.
 */
@AutoConfiguration(
    before = SecurityAutoConfiguration.class,
    beforeName = {
      "org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientAutoConfiguration",
      "org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientWebSecurityAutoConfiguration",
      "org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration"
    })
@EnableMethodSecurity
public class ResourceServerAutoConfiguration {

  /** Tout exige un jeton, sauf les lectures listées dans {@code nexmart.security.public-get-paths}. */
  @Bean
  SecurityFilterChain apiSecurity(
      HttpSecurity http,
      @Value("${nexmart.security.public-get-paths:/actuator/info}") String[] publicGetPaths)
      throws Exception {
    return http.csrf(AbstractHttpConfigurer::disable) // pas de cookie de session, donc pas de CSRF
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers("/actuator/health/**", "/actuator/info")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, publicGetPaths)
                    .permitAll()
                    .anyRequest()
                    .authenticated())
        .oauth2ResourceServer(
            oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakRoles())))
        .build();
  }

  /** Keycloak range les rôles dans realm_access.roles ; Spring attend des autorités ROLE_X. */
  private static JwtAuthenticationConverter keycloakRoles() {
    var converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(ResourceServerAutoConfiguration::authorities);
    return converter;
  }

  static Collection<GrantedAuthority> authorities(Jwt jwt) {
    Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
    if (realmAccess == null || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
      return List.of();
    }
    return roles.stream()
        .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
        .toList();
  }
}
