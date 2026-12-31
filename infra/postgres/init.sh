#!/bin/bash
# Une base et un utilisateur par service : aucun service ne peut lire la base d'un autre.
set -euo pipefail

create_service_db() {
  local name="$1" password="$2"
  psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d postgres \
    -v db="${name}_db" -v usr="${name}_svc" -v pwd="$password" <<'SQL'
CREATE USER :"usr" PASSWORD :'pwd';
CREATE DATABASE :"db" OWNER :"usr";
REVOKE CONNECT ON DATABASE :"db" FROM PUBLIC;
SQL
}

create_service_db catalog "$CATALOG_DB_PASSWORD"
create_service_db inventory "$INVENTORY_DB_PASSWORD"
create_service_db order "$ORDER_DB_PASSWORD"
create_service_db payment "$PAYMENT_DB_PASSWORD"
create_service_db notif "$NOTIFICATION_DB_PASSWORD"
