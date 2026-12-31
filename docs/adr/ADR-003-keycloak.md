# ADR-003 : Keycloak pour l'identité

Statut : proposé · Date : 2026-12-27

## Contexte
Il faut des comptes, des rôles et des jetons vérifiables par sept services.

## Options étudiées
1. **Keycloak** : complet, éprouvé, configuration versionnée dans un fichier.
2. **Spring Authorization Server** : plus léger, mais inscription, mots de passe et force brute restent à écrire.
3. **Service maison** : écarté, on n'invente pas la sécurité.

## Décision
Option 1. Chaque service vérifie le jeton lui-même. Les services se parlent avec leur propre identité (rôle `INTERNAL`).

## Conséquences
- \+ Aucun mot de passe dans notre code ni dans nos bases.
- − Un conteneur de plus, environ 1 Go de mémoire.
- Ressource d'un autre utilisateur : réponse 404 et non 403, pour ne pas révéler qu'elle existe.
- Le client `nexmart-cli` (connexion par mot de passe) sert aux tests locaux et ne doit jamais exister en production.
