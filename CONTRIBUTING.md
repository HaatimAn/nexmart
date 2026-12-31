# Contribuer

1. Une branche courte par tâche : `feat/US-08-cancel-order`, `fix/...`, `docs/...`.
2. Commits : `feat(order): ...`, `fix(inventory): ...`, `docs: ...`.
3. Avant de pousser : `mvn spotless:apply` puis `mvn verify`.
4. Une pull request de moins de 400 lignes. Jamais de push direct sur `main`.

## Ajouter un service
1. Copier la structure `api`, `application`, `domain`, `infrastructure` d'un service existant.
2. L'ajouter aux modules du `pom.xml`, à `compose.yaml`, à `init.sh` et à la CI.
3. Écrire son contrat dans `contracts/` avant le code.

Une migration Flyway appliquée ne se modifie jamais : on en ajoute une nouvelle.
