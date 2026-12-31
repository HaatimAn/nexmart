# ADR-011 : Spring Boot 3.5.16

Statut : proposé · Date : 2026-12-27

## Contexte
Le dossier fixe Spring Boot 3.5.x. La version 3.5.16 (25 juin 2026) est la dernière publiée en open source pour cette branche : https://spring.io/blog/2026/06/25/spring-boot-3-5-16-available-now/

Spring Cloud suit la même branche : 2025.0.3.

## Options étudiées
1. **3.5.16** : conforme au dossier, exemples du cours utilisables tels quels, plus de correctif de sécurité gratuit.
2. **4.x** : maintenue, mais noms de starters et Jackson 3 à adapter à dix jours de la release.

## Décision
Option 1.

## Conséquences
- − Dette assumée : une faille publiée après juin 2026 peut ne pas avoir de correctif gratuit. Le passage à la 4.x est la première action après la release.
