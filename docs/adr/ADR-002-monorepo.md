# ADR-002 : Un dépôt Maven multi-modules

Statut : proposé · Date : 2026-12-27

## Contexte
Très petite équipe, délai court, un seul dépôt à évaluer.

## Options étudiées
1. **Monorepo** : un clone, une CI, un changement de contrat en une seule PR.
2. **Un dépôt par service** : indépendance maximale, mais versions et CI à répéter.

## Décision
Option 1. Un seul Dockerfile paramétré par `SERVICE`, car les images sont identiques au nom du service près.

## Conséquences
- \+ Versions communes dans le POM parent.
- − La CI reconstruit tous les services à chaque changement.
