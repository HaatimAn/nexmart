# ADR-005 : Saga orchestrée par order-service

Statut : proposé · Date : 2026-12-27

## Contexte
Une commande modifie trois bases : commande, stock, paiement. Aucune transaction SQL ne les couvre ensemble.

## Options étudiées
1. **Transaction distribuée (2PC)** : bloque des verrous sur tous les services pendant l'appel au PSP ; Kafka n'y participe pas simplement.
2. **Chorégraphie** : chaque service réagit aux événements des autres. Personne ne connaît l'état global.
3. **Orchestration** : un service donne les ordres et garde l'état en base.

## Décision
Option 3. Tout le déroulé est dans `OrderSagaOrchestrator`, l'état dans `saga_state`.

## Conséquences
- \+ Le flux se lit et se teste à un seul endroit. Il reprend après un redémarrage.
- \+ Réponses tardives compensées : stock réservé après l'abandon, il est rendu ; paiement accepté après l'annulation, il est remboursé.
- − Pendant quelques secondes, les services ne sont pas d'accord entre eux. L'API l'annonce : 202 et statut `PENDING`.
- Abandon après 2 minutes sans réponse et 3 relances, soit 8 minutes, avant les 15 minutes de la réservation.
