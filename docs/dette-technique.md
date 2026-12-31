# Dette technique

| Raccourci | Impact | Remboursement |
|---|---|---|
| Spring Boot 3.5 sans correctif gratuit depuis juin 2026 | Failles futures non corrigées | Passer à la 4.x (ADR-011) |
| Une seule réplique par service | Pas de montée en charge | Garantir l'ordre du relais par commande (ADR-006) |
| Appel au PSP pendant la transaction SQL | Une connexion occupée si le PSP est lent | Séparer l'appel et l'enregistrement |
| Pas de trace ni de tableau de bord | Diagnostic par les logs seulement | OpenTelemetry et Grafana (US-19, US-20) |
| Vendeurs et catégories créés par script | Aucune inscription de vendeur | US-16 |
| Contrats OpenAPI écrits à la main | Peuvent s'écarter du code | springdoc et comparaison dans la CI |
