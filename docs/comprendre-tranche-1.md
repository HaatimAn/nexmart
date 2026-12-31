# Comprendre la tranche 1

Objectif : pouvoir expliquer chaque choix devant le jury. Lisez les fichiers dans l'ordre indiqué, code ouvert à côté.

## Le parcours

```mermaid
sequenceDiagram
  actor C as Client
  participant O as order
  participant I as inventory
  participant P as payment
  C->>O: POST /orders + Idempotency-Key
  O->>O: Order PENDING + message dans l'outbox (même transaction)
  O-->>C: 202 Accepted
  O->>I: ReserveStock
  I->>O: StockReserved
  O->>P: AuthorizePayment
  alt accepté
    P->>O: PaymentAuthorized
    O->>I: CommitStock
    Note over O: CONFIRMED
  else refusé
    P->>O: PaymentDeclined
    O->>I: ReleaseStock
    Note over O: CANCELLED, stock rendu
  end
```

Si le stock manque dès le début : `REJECTED`, et le paiement n'est jamais demandé.

## Ordre de lecture

1. **`Order.java`** : la machine à états. `transition()` refuse tout passage non prévu.
2. **`PlaceOrderUseCase` puis `OrderRegistrar`** : le prix est lu dans le catalogue *avant* la transaction, pour ne pas garder une connexion SQL pendant un appel réseau. Ensuite commande, clé d'idempotence et premier message sont écrits ensemble.
3. **`OrderSagaOrchestrator`** : une méthode par réponse possible. Chaque méthode est une transaction.
4. **`ReservationService` et `JpaStockRepository`** : la réservation atomique.
5. **`OutboxRelay`** : l'envoi à Kafka.
6. **`PaymentService`** : un seul débit par commande.

## Les quatre protections contre les doublons

| Doublon | Protection |
|---|---|
| Double clic du client | clé primaire `idempotency_keys` |
| Même message Kafka reçu deux fois | clé primaire `processed_messages` |
| Relance de la saga (nouveau message, même commande) | recherche de la réservation ou du paiement existant |
| Bug dans le code Java | contraintes `UNIQUE` et `CHECK` en base |

## Questions probables du jury

**Que se passe-t-il si Kafka tombe après l'enregistrement de la commande ?**
Le message est dans `outbox_events`, écrit avec la commande. Le relais réessaie toutes les 500 ms. La commande attend en `PENDING`, rien n'est perdu.

**Pourquoi 500 clients ne peuvent-ils pas acheter 100 articles ?**
La condition est dans le `WHERE` de l'`UPDATE`. PostgreSQL verrouille la ligne, et chaque requête relit la valeur à jour avant de modifier. La 101e ne modifie aucune ligne : on répond « stock insuffisant ».

**Pourquoi marquer le message comme traité dans la même transaction que son effet ?**
Séparés, une panne entre les deux donnerait soit un double effet, soit un message perdu.

**Un client peut-il payer une commande annulée ?**
Le paiement peut arriver après l'annulation. La saga le voit et envoie `RefundPayment`. Test : `refunds_a_payment_that_arrives_after_the_cancellation`.

**Et si la réservation expire juste avant la confirmation ?**
`commit()` essaie de reprendre le stock. S'il est parti, la commande est annulée et remboursée.

**Pourquoi 202 et pas 201 ?**
La réponse part avant la fin du traitement. Le client suit la commande avec l'adresse de l'en-tête `Location`.

## Exercices avant la démo

1. Dans `JpaStockRepository.tryReserve`, retirez la condition `>=`, puis lancez `mvn verify`. Quelle protection prend le relais ? Remettez la ligne.
2. Arrêtez `payment-service`, passez une commande, regardez son statut, redémarrez-le.
3. Dessinez la saga de mémoire, avec les deux échecs.

## Limites connues

- L'appel au PSP simulé se fait pendant la transaction. `tok_slow` garde donc une connexion 3 s. Acceptable pour une démo, à corriger avec un vrai PSP.
- Une seule réplique par service (ADR-006).
- Un `traceId` dans les erreurs viendra avec l'observabilité.
