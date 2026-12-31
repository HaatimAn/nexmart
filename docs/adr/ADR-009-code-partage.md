# ADR-009 : Un chassis minimal, pas d'objets métier partagés

Statut : proposé · Date : 2026-12-27

## Contexte
Erreurs, sécurité, outbox et doublons sont identiques dans chaque service.

## Options étudiées
1. **Bibliothèque `nexmart-chassis`** limitée à la technique.
2. **Tout dupliquer** : indépendance totale, mais une correction de sécurité à refaire six fois.
3. **Partager aussi les DTO** : recrée un monolithe distribué.

## Décision
Option 1. Chaque service définit ses propres messages à partir des contrats, même s'ils se ressemblent.

## Conséquences
- \+ Une correction de sécurité au même endroit.
- − Un changement du chassis oblige à reconstruire tous les services.
- La passerelle ne l'utilise pas : elle est réactive (WebFlux), le chassis est fait pour Spring MVC.
