package ma.nexmart.order.domain;

/** Client connecté : {@code id} est le "sub" du jeton Keycloak. */
public record Customer(String id, String email) {}
