# ADR-004 : Kafka comme courtier de messages

Statut : proposé · Date : 2026-12-27

## Contexte
La saga demande des messages durables, dans l'ordre pour une même commande, lus par plusieurs services.

## Options étudiées
1. **Kafka** : ordre garanti par clé, messages conservés et relisibles, plusieurs groupes de lecteurs.
2. **RabbitMQ** : plus simple et plus léger, mais un message lu disparaît et l'ordre est plus délicat avec plusieurs lecteurs.

## Décision
Option 1, imposée par le dossier et adaptée au besoin.

## Conséquences
- \+ `cart-service` et `notification-service` lisent le même événement sans se gêner.
- − Livraison au moins une fois : chaque lecteur doit ignorer les doublons.
- Un message illisible part dans `<topic>.DLT` au lieu de bloquer la file.
