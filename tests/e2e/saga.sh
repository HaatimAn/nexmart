#!/usr/bin/env bash
# Rejoue le parcours complet (US-06 et controle d'acces) a travers la passerelle.
set -euo pipefail
cd "$(dirname "$0")/../.."

GATEWAY=${GATEWAY_URL:-http://localhost:8080}
API=$GATEWAY/api/v1
KEYCLOAK=${KEYCLOAK_URL:-http://localhost:8180}
MAIL=${MAIL_URL:-http://localhost:8025}
COMPOSE=(docker compose -f infra/compose/compose.yaml)
PASSWORD=${DEMO_USER_PASSWORD:-$(sed -n 's/^DEMO_USER_PASSWORD=//p' infra/compose/.env | tr -d '\r')}
JSON='Content-Type: application/json'

fail() { echo "ECHEC : $*" >&2; exit 1; }
uuid() { printf '%04x%04x-%04x-4%03x-8%03x-%04x%04x%04x' $RANDOM $RANDOM $RANDOM $((RANDOM % 4096)) $((RANDOM % 4096)) $RANDOM $RANDOM $RANDOM; }

token() {
  curl -fsS "$KEYCLOAK/realms/nexmart/protocol/openid-connect/token" \
    -d grant_type=password -d client_id=nexmart-cli -d "username=$1" --data-urlencode "password=$PASSWORD" |
    sed -E 's/.*"access_token":"([^"]+)".*/\1/'
}
# status <arguments de curl> : affiche seulement le code HTTP
status() { curl -sS -o /dev/null -w '%{http_code}' "$@"; }
expect() { [[ $2 == "$1" ]] || fail "$3 : HTTP $1 attendu, recu $2"; }
available() { curl -fsS "$API/stock-items/$1" | sed -E 's/.*"available":([0-9]+).*/\1/'; }

# order <produit> <jeton de paiement> <cle d'idempotence> : affiche l'identifiant de la commande
order() {
  curl -fsS -X POST "$API/orders" -H "$CLIENT" -H "Idempotency-Key: $3" -H "$JSON" -d '{
      "lines": [{"productId": '"$1"', "quantity": 1}], "paymentToken": "'"$2"'",
      "shippingAddress": {"fullName": "Sara Test", "street": "1 rue A", "city": "Oujda",
                          "postalCode": "60000", "phone": "+212600000000"}}' |
    sed -E 's/^\{"id":"([^"]+)".*/\1/'
}

# await <description> <texte attendu> <arguments de curl>
await() {
  local what=$1 expected=$2 body="" start=$SECONDS
  shift 2
  while ((SECONDS - start < 30)); do
    body=$(curl -sS "$@")
    if [[ $body == *"$expected"* ]]; then
      echo "   $what : $((SECONDS - start)) s environ"
      return
    fi
    sleep 0.5
  done
  fail "$what : \"$expected\" attendu, recu : $body"
}
await_status() { await "$2" "\"status\":\"$2\"" "$API/orders/$1" -H "$CLIENT"; }
await_stock() { await "stock a $2" "\"available\":$2}" "$API/stock-items/$1"; }

CLIENT="Authorization: Bearer $(token client1)"
OTHER_CLIENT="Authorization: Bearer $(token client2)"
VENDOR="Authorization: Bearer $(token vendeur1)"
OTHER_VENDOR="Authorization: Bearer $(token vendeur2)"
PRODUCT='{"categoryId": 1, "name": "Plateau grave", "description": "Test", "price": 300.00}'

echo "1. Controle d'acces"
expect 401 "$(status "$API/orders")" "commandes sans jeton"
expect 403 "$(status "$API/orders" -H "$VENDOR")" "commandes d'un vendeur"
expect 403 "$(status -X POST "$API/products" -H "$CLIENT" -H "$JSON" -d "$PRODUCT")" "produit cree par un client"
expect 403 "$(status "$GATEWAY/internal/v1/products/prices?ids=1" -H "$CLIENT")" "adresse interne"

echo "2. Un vendeur cree un produit et declare 3 unites"
id=$(curl -fsS -X POST "$API/products" -H "$VENDOR" -H "$JSON" -d "$PRODUCT" | sed -E 's/^\{"id":([0-9]+).*/\1/')
await_stock "$id" 0
expect 404 "$(status -X PUT "$API/products/$id" -H "$OTHER_VENDOR" -H "$JSON" -d "$PRODUCT")" "produit d'un autre vendeur"
expect 404 "$(status -X PUT "$API/stock-items/$id" -H "$OTHER_VENDOR" -H "$JSON" -d '{"onHand": 9}')" "stock d'un autre vendeur"
expect 200 "$(status -X PUT "$API/stock-items/$id" -H "$VENDOR" -H "$JSON" -d '{"onHand": 3}')" "declaration du stock"

echo "3. Panier, commande payee, e-mail"
expect 200 "$(status -X PUT "$API/carts/me/items/$id" -H "$CLIENT" -H "$JSON" -d '{"quantity": 1}')" "ajout au panier"
key=$(uuid)
order=$(order "$id" tok_ok "$key")
await_status "$order" CONFIRMED
await_stock "$id" 2
await "panier vide" '"items":[]' "$API/carts/me" -H "$CLIENT"
await "e-mail recu" "$order" "$MAIL/api/v1/messages"
expect 404 "$(status "$API/orders/$order" -H "$OTHER_CLIENT")" "commande d'un autre client"

echo "4. Double clic : meme cle, meme commande"
[[ $(order "$id" tok_ok "$key") == "$order" ]] || fail "une deuxieme commande a ete creee"
await_stock "$id" 2

echo "5. Paiement refuse : stock rendu"
await_status "$(order "$id" tok_declined "$(uuid)")" CANCELLED
await_stock "$id" 2

echo "6. Stock insuffisant : commande rejetee"
await_status "$(order 3 tok_ok "$(uuid)")" REJECTED

echo "7. Tous les messages de la saga renvoyes : aucun double effet"
"${COMPOSE[@]}" exec -T postgres psql -q -U postgres -d order_db \
  -c "UPDATE outbox_events SET published_at = NULL"
sleep 5
await_stock "$id" 2

echo "SUCCES : 7 scenarios verifies"
