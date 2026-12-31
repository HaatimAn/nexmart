# Runbook : outbox bloquée

**Symptôme** : des commandes restent `PENDING`. **Impact** : elles n'avancent plus, rien n'est perdu.

## Diagnostic
```bash
docker compose -f infra/compose/compose.yaml ps kafka
docker compose -f infra/compose/compose.yaml logs order-service | grep "Publication différée"
docker compose -f infra/compose/compose.yaml exec postgres psql -U postgres -d order_db \
  -c "SELECT count(*), min(created_at) FROM outbox_events WHERE published_at IS NULL"
```

## Remède
- Kafka arrêté : `docker compose -f infra/compose/compose.yaml up -d kafka`. Le relais reprend seul, dans l'ordre.
- Toujours bloqué : lire l'erreur dans les logs. Ne jamais supprimer une ligne de l'outbox à la main.
