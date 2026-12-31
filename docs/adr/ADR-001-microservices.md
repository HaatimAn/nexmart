# ADR-001 : Microservices plutôt que monolithe modulaire

Statut : proposé · Date : 2026-12-27

## Contexte
Le catalogue est lu environ 50 fois plus que la commande n'est utilisée. Le paiement change rarement, le catalogue chaque semaine. Le module demande de pratiquer les systèmes distribués.

## Options étudiées
1. **Monolithe modulaire** : une base, une transaction SQL, un déploiement. Bien plus simple. Une panne ou un pic touche tout.
2. **Microservices** : chaque domaine monte en charge et tombe seul. Il faut gérer réseau, messages, cohérence à terme et supervision.

## Décision
Option 2.

## Conséquences
- \+ Le stock et la commande peuvent être répliqués seuls. Une panne du paiement n'empêche pas de prendre des commandes.
- − Une transaction SQL devient une saga avec compensations (ADR-005), une outbox (ADR-006) et des messages idempotents.
- − Quatre bases et Kafka à lancer en local.
- Pour une vraie entreprise de cette taille, le monolithe modulaire serait le meilleur premier choix. L'objectif pédagogique fait la différence.
