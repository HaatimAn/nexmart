# Journal d'usage de l'IA

Règle : la colonne « Vérification » ne contient que ce qui a réellement été fait. « À compléter » reste tant que ce n'est pas le cas.

| Date | Membre | Outil | Demande (résumé) | Réponse retenue ou corrigée | Vérification faite | PR |
|---|---|---|---|---|---|---|
| 27/12/2026 | À compléter | Claude (Opus 5.6) | Lire le cahier des charges et proposer un plan jusqu'au 06/01 | Plan : saga d'abord, sans Kubernetes, search-service ni frontend | Plan relu et validé par l'étudiant | - |
| 27/12/2026 | À compléter | Claude (Opus 5.6) | Générer la tranche 1 : saga, stock, paiement, tests, Compose, CI, ADR | Code complet. Trois écarts avec les exemples du dossier (ADR-006 et 007) | **Par l'IA** : 32 tests unitaires exécutés avec des bouchons à la place de Spring, JUnit et AssertJ ; 2 000 scénarios simulés ; migrations et concurrence sur PostgreSQL 16. **Par l'étudiant** : à compléter (`mvn verify`, `saga.sh`, relecture) | À compléter |
| 27/12/2026 | À compléter | Claude (Opus 5.6) | Terminer le Socle : Keycloak, passerelle, catalogue, stock vendeur, panier, e-mails, documentation | Code complet. Délai de lecture du catalogue réduit de 2 s à 1 s : avec un réessai, l'exemple du dossier dépasse l'objectif de 3 s | **Par l'IA** : 43 tests unitaires avec bouchons, 2 000 scénarios simulés, migrations sur PostgreSQL 16, Compose validé. Ni Spring, ni Kafka, ni Keycloak lancés. **Par l'étudiant** : à compléter | À compléter |
