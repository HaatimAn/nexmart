# Comprendre la tranche 2

## Qui a le droit de faire quoi

```mermaid
sequenceDiagram
  actor C as Client
  participant K as Keycloak
  participant G as api-gateway
  participant O as order
  participant A as catalog
  C->>K: identifiant + mot de passe
  K-->>C: jeton signé (5 min)
  C->>G: requête + jeton
  G->>G: jeton valide ? débit respecté ?
  G->>O: requête + jeton
  O->>O: jeton valide ? rôle CUSTOMER ? commande du client ?
  O->>K: jeton au nom d'order-service
  O->>A: prix + jeton du service (rôle INTERNAL)
```

Trois contrôles différents :

| Contrôle | Où | Réponse |
|---|---|---|
| Qui êtes-vous ? | `ResourceServerAutoConfiguration` et passerelle | 401 |
| Avez-vous le bon rôle ? | `@PreAuthorize` | 403 |
| Est-ce à vous ? | dans la requête SQL, ex. `findByIdAndVendorId` | 404 |

## Ordre de lecture

1. **`ResourceServerAutoConfiguration`** : tout exige un jeton, sauf une liste de lectures publiques.
2. **`GatewaySecurityConfig`** et le `application.yml` de la passerelle : routes et limite de débit.
3. **`ProductService`** : le vendeur vient du jeton, jamais de la requête.
4. **`VendorStockService`** : même principe que la réservation, la condition est dans l'`UPDATE`.
5. **`CatalogHttpAdapter`** : délai, réessai, disjoncteur.
6. **`RedisCartRepository`** et **`NotificationService`**.

## Questions probables du jury

**Si la passerelle vérifie déjà le jeton, pourquoi recommencer dans chaque service ?**
Défense en profondeur. Quelqu'un qui atteint un service sans passer par la passerelle n'obtient rien.

**Pourquoi deux adresses pour Keycloak ?**
Le jeton contient l'adresse publique (`localhost:8180`). Dans Docker, les services joignent Keycloak par `keycloak:8080`. On vérifie l'émetteur avec la première et on télécharge les clés avec la seconde.

**Un vendeur peut-il baisser son stock sous les commandes en cours ?**
Non : `reserved <= onHand` est dans le `WHERE`. Réponse 422.

**Que se passe-t-il si le catalogue est arrêté ?**
Deux essais courts puis 503 en moins de 3 secondes. Si la moitié des appels échouent, le disjoncteur s'ouvre et on répond tout de suite. On n'invente jamais un prix.

**Pourquoi vider le panier à la confirmation et pas à la commande ?**
Si le paiement est refusé, le client retrouve son panier.

**Un e-mail peut-il partir deux fois ?**
Oui, rarement : si le service s'arrête entre l'envoi et la fin de la transaction. On préfère un doublon à un oubli.

## Exercices avant la démo

1. Décodez un jeton sur votre poste et retrouvez `sub`, `iss` et `realm_access.roles`.
2. Arrêtez `catalog-service`, passez une commande, chronométrez la réponse.
3. Arrêtez `notification-service`, commandez, redémarrez-le : l'e-mail arrive-t-il ?
