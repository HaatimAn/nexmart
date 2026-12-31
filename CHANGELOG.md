# Changelog

Format : [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/).

## [Non publié]
### Ajouté
- Connexion Keycloak, rôles et contrôle du propriétaire sur chaque ressource.
- Passerelle avec limite de débit, seul point d'entrée.
- Catalogue avec recherche, produits et stock gérés par le vendeur.
- Panier Redis et e-mails de suivi.
- Disjoncteur entre commande et catalogue.
- Images publiées sur GHCR et analyse Trivy.
- Saga de commande orchestrée : réservation, paiement, confirmation, compensations.
- Services order, inventory et payment.
- Outbox, messages idempotents et topics d'erreurs.
- Docker Compose, CI, scénarios de bout en bout.
