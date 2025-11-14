#!/usr/bin/env bash
set -euo pipefail

BASE_URL=${BASE_URL:-"http://localhost:8080/api"}
USER_ID=${USER_ID:-1}

function post() {
  local path=$1
  local body=$2
  curl -sS -H "Content-Type: application/json" -H "X-User-Id: ${USER_ID}" -X POST "${BASE_URL}${path}" -d "${body}"
}

echo "# Smoke: fanfare"
IDEMP="ci-$RANDOM-$(date +%s)"
post "/draw/orders" "{\"poolId\":1,\"mode\":\"fanfare\",\"count\":5,\"idempotencyKey\":\"$IDEMP\"}"
echo
echo "# Repeat idem (should reuse)"
post "/draw/orders" "{\"poolId\":1,\"mode\":\"fanfare\",\"count\":5,\"idempotencyKey\":\"$IDEMP\"}"
echo

echo "# Smoke: infinite"
IDEMP2="ci-$RANDOM-$(date +%s)"
post "/draw/orders" "{\"poolId\":2,\"mode\":\"infinite\",\"count\":10,\"idempotencyKey\":\"$IDEMP2\"}"
echo

echo "# Done"


