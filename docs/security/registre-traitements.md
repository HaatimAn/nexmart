# Registre des traitements (loi 09-08)

Projet pédagogique : toutes les données sont fictives. Ce registre décrit ce que ferait la plateforme réelle.

| Donnée | Où | Finalité | Conservation proposée |
|---|---|---|---|
| Nom, e-mail, mot de passe (haché) | Keycloak | Compte et connexion | Vie du compte |
| Adresse de livraison, téléphone, e-mail | `order_db.orders` | Livrer et informer | À valider avec un juriste (obligations comptables) |
| E-mail dans les messages | `outbox_events`, Kafka | Envoyer l'e-mail | 7 jours |
| Historique des notifications, sans adresse | `notif_db` | Consultation par le client | 1 an |
| Panier | Redis | Retrouver ses articles | 30 jours |

- **Jamais collecté** : numéro de carte. Seul un jeton opaque circule, effacé à la fin de la saga ; il reste jusqu'à 7 jours dans l'outbox.
- **Logs** : identifiants techniques seulement.
- **Accès et suppression** : à la demande, supprimer le compte Keycloak, le panier et les notifications, puis anonymiser l'adresse des commandes. Procédure manuelle pour l'instant.
