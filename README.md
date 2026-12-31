# NexMart

Marketplace multi-vendeurs en microservices (Java 21, Spring Boot 3.5). Projet de synthèse SUP351, SupMTI Oujda.

**Une commande est confirmée si le stock est réservé et le paiement accepté. Sinon, tout est annulé proprement : jamais de survente, jamais de double débit.**

## Démarrer

Prérequis : Docker (16 Go de RAM conseillés). Java 21 et Maven 3.9 pour lancer les tests.

```bash
cp infra/compose/.env.example infra/compose/.env
docker compose -f infra/compose/compose.yaml up -d --build --wait
bash tests/e2e/saga.sh
```

Le script vérifie 7 scénarios, du contrôle d'accès à la vente. Le premier démarrage télécharge les dépendances et peut durer plusieurs minutes. Sous Windows, lancez ces commandes dans Git Bash.

## Tester

```bash
mvn test      # tests unitaires, sans Docker
mvn verify    # + tests d'intégration (Docker doit tourner)
mvn spotless:apply    # formate le code
```

## Essayer

| Adresse | Contenu |
|---|---|
| http://localhost:8080/api/v1/products | API, par la passerelle |
| http://localhost:8180 | Keycloak (`admin`, mot de passe dans `.env`) |
| http://localhost:8025 | e-mails reçus (Mailpit) |

Collection Bruno : `tests/api/nexmart`, environnement `local`, à lancer dossier par dossier. Donnez à la variable secrète `password` la valeur de `DEMO_USER_PASSWORD`.

| Compte de test | Rôle |
|---|---|
| `client1`, `client2` | client |
| `vendeur1` (produits 1 et 2), `vendeur2` (3 et 42) | vendeur |
| `admin1` | administrateur (aucune fonction pour l'instant) |

| Jeton de paiement | Effet |
|---|---|
| `tok_ok` | accepté |
| `tok_slow` | accepté après 3 s |
| `tok_declined` | refusé |

Repartir de zéro : `docker compose -f infra/compose/compose.yaml down -v`.

## Services

| Service | Rôle | Données |
|---|---|---|
| api-gateway | porte d'entrée, jeton, limite de débit | Redis |
| catalog-service | produits, catégories, vendeurs | PostgreSQL |
| inventory-service | stock, réservations | PostgreSQL |
| cart-service | panier, 30 jours | Redis |
| order-service | commandes, saga | PostgreSQL |
| payment-service | paiement simulé | PostgreSQL |
| notification-service | e-mails | PostgreSQL |

## Documentation

- Comprendre le code : [tranche 1, la saga](docs/comprendre-tranche-1.md) puis [tranche 2, sécurité et services](docs/comprendre-tranche-2.md)
- [Architecture C4](docs/architecture/c4.md), [décisions (ADR)](docs/adr), [dette technique](docs/dette-technique.md)
- [API REST](contracts/openapi), [messages Kafka](contracts/asyncapi)
- [Menaces](docs/security/menaces.md), [données personnelles](docs/security/registre-traitements.md)
- [Objectifs de service](docs/operations/slo.md), [runbooks](docs/operations)
- [Contribuer](CONTRIBUTING.md)

## Usage de l'IA

Le code et la documentation ont été générés avec Claude (Anthropic) à partir du cahier des charges. Détail et vérifications : [journal IA](docs/ia-journal.md).
