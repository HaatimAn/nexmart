# Runbook : messages en erreur (DLT)

**Symptôme** : un message n'a pas pu être traité après 3 nouveaux essais. **Impact** : la commande concernée attend, puis est relancée ou annulée par la saga.

## Diagnostic
```bash
docker compose -f infra/compose/compose.yaml exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server kafka:9092 --topic inventory.commands.v1.DLT --from-beginning \
  --property print.key=true --property print.headers=true --timeout-ms 5000
```
L'en-tête `kafka_dlt-exception-message` donne la cause.

## Remède
1. Corriger la cause et redéployer.
2. Rejouer depuis l'outbox de l'émetteur, avec l'`eventId` du message :
   `UPDATE outbox_events SET published_at = NULL WHERE id = '<eventId>';`

Rejouer est sans danger : un message déjà traité est ignoré. L'outbox garde les messages 7 jours.
