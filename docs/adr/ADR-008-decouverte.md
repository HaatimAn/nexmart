# ADR-008 : Découverte des services par le DNS

Statut : proposé · Date : 2026-12-27

## Contexte
La passerelle et `order-service` doivent trouver les autres services.

## Options étudiées
1. **DNS de la plateforme** : Docker Compose et Kubernetes donnent déjà un nom à chaque service.
2. **Eureka ou Consul** : utile sans plateforme, mais un serveur de plus à exploiter.

## Décision
Option 1. Les adresses viennent de variables d'environnement.

## Conséquences
- \+ Aucun code ni serveur supplémentaire ; même principe en local et sur Kubernetes.
- − Répartition de charge laissée à la plateforme.
