# Modèle de menaces (STRIDE)

| Menace | Exemple dans NexMart | Protection | Preuve |
|---|---|---|---|
| Usurpation | Se faire passer pour un autre client | Jeton signé par Keycloak, vérifié par chaque service | Tests 401 des contrôleurs |
| Falsification | Envoyer son propre prix | Le prix est lu dans le catalogue ; il n'existe pas dans la requête | `CreateOrderRequest` |
| Répudiation | « Je n'ai pas passé cette commande » | Commande liée au `sub` du jeton et datée | Table `orders` ; journal d'audit à faire (US-18) |
| Divulgation | Lire la commande d'un autre | Propriétaire dans la requête SQL, réponse 404 | `saga.sh`, scénario 3 |
| Déni de service | Robot qui inonde l'API | 20 requêtes par seconde et par utilisateur | Passerelle, réponse 429 |
| Élévation de privilège | Un client crée un produit | Rôle `VENDOR` et boutique active | `saga.sh`, scénario 1 |

## Limites connues
- Kafka, PostgreSQL et Redis ne sont pas chiffrés. Ils ne sont joignables que dans le réseau Docker.
- Pas de HTTPS en local. Il est obligatoire avant toute mise en ligne.
