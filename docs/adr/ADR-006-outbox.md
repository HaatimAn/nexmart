# ADR-006 : Outbox avec relais par scrutation

Statut : proposé · Date : 2026-12-27

## Contexte
Enregistrer une commande et prévenir Kafka sont deux systèmes différents. Une panne entre les deux perdrait un message ou en enverrait un faux.

## Options étudiées
1. **Envoi direct à Kafka** : simple, mais incohérent en cas de panne.
2. **Outbox et scrutation** : le message est écrit dans la même transaction SQL ; un relais l'envoie toutes les 500 ms.
3. **Outbox et Debezium** : pas de scrutation, mais un composant de plus à exploiter.

## Décision
Option 2.

## Conséquences
- \+ Aucun message perdu, aucun message sans commande.
- − Doublons possibles si le relais s'arrête juste après l'envoi : chaque consommateur note les `eventId` traités dans la même transaction que leur effet.
- − Avec plusieurs répliques d'un même service, l'ordre des messages d'une commande n'est plus garanti par le relais. Limite acceptée : une seule réplique.
- Écart avec le dossier : tri par numéro de séquence et non par `created_at`, car deux messages d'une même transaction ont la même date. Migration numérotée 0.1 et non 900, car Flyway refuse par défaut une V2 après une V900.
