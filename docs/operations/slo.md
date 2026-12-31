# Objectif de service : passer une commande

- **Mesure (SLI)** : part des `POST /api/v1/orders` sans erreur 5xx et en moins de 400 ms.
- **Objectif (SLO)** : 99,5 % sur 30 jours.
- **Budget d'erreur** : 0,5 %, soit environ 3 h 36 par mois.
- **Règle** : budget épuisé, on arrête les nouveautés et on stabilise.

Non mesuré pour l'instant : l'observabilité (US-19, US-20) est du niveau Pro.
