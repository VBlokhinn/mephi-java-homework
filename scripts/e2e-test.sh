#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${1:-http://127.0.0.1:8080}"
LOGIN="e2e_user_$(date +%s)_$$"
PASS="demo_pass_2026"

echo "Waiting for service at $BASE_URL/health..."
for i in $(seq 1 30); do
  if curl -fsS "$BASE_URL/health" >/dev/null 2>&1; then
    break
  fi
  if [ "$i" -eq 30 ]; then
    echo "Service did not become ready within 30s" >&2
    exit 1
  fi
  sleep 1
done

request_step() {
  local method="$1"
  local path="$2"
  local expected_code="$3"
  local data="${4:-}"
  local tmp_file
  tmp_file="$(mktemp)"

  local code
  if [ -n "$data" ]; then
    code="$(curl -sS -o "$tmp_file" -w '%{http_code}' -X "$method" \
      -H 'Content-Type: application/json' \
      -d "$data" \
      "$BASE_URL$path")"
  else
    code="$(curl -sS -o "$tmp_file" -w '%{http_code}' -X "$method" "$BASE_URL$path")"
  fi

  local body
  body="$(cat "$tmp_file")"
  rm -f "$tmp_file"

  if [ "$code" != "$expected_code" ]; then
    echo "FAIL $method $path: expected HTTP $expected_code, got $code. Body: $body" >&2
    exit 1
  fi

  echo "OK   $method $path -> HTTP $code: $body" >&2
  printf '%s' "$body"
}

echo "=== Running E2E API scenario for $LOGIN ==="
request_step GET "/health" 200 >/dev/null
request_step POST "/api/users/register" 201 "{\"login\":\"$LOGIN\",\"password\":\"$PASS\"}" >/dev/null
request_step POST "/api/users/login" 200 "{\"login\":\"$LOGIN\",\"password\":\"$PASS\"}" >/dev/null
request_step POST "/api/wallets/income" 201 "{\"login\":\"$LOGIN\",\"amount\":100000,\"category\":\"Salary\",\"description\":\"Monthly income\"}" >/dev/null
request_step POST "/api/wallets/budget" 200 "{\"login\":\"$LOGIN\",\"category\":\"Food\",\"limit\":25000}" >/dev/null
request_step POST "/api/wallets/expense" 201 "{\"login\":\"$LOGIN\",\"amount\":20000,\"category\":\"Food\",\"description\":\"Supermarket\"}" >/dev/null
WALLET_JSON="$(request_step GET "/api/wallets?login=$LOGIN" 200)"

python3 - "$WALLET_JSON" "$LOGIN" << 'EOF'
import json
import sys

wallet = json.loads(sys.argv[1])
expected_login = sys.argv[2]

assert wallet["userLogin"] == expected_login, f"Unexpected userLogin: {wallet}"
assert abs(wallet["balance"] - 80000.0) < 0.001, f"Unexpected balance: {wallet}"
assert abs(wallet["totalIncome"] - 100000.0) < 0.001, f"Unexpected totalIncome: {wallet}"
assert abs(wallet["totalExpense"] - 20000.0) < 0.001, f"Unexpected totalExpense: {wallet}"
assert wallet["operationsCount"] == 2, f"Unexpected operationsCount: {wallet}"
assert abs(wallet["categoryBudgets"]["Food"] - 25000.0) < 0.001, f"Unexpected budget: {wallet}"
print("E2E assertions passed:", json.dumps(wallet, ensure_ascii=False))
EOF
