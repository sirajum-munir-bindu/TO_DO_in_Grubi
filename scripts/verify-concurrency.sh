#!/usr/bin/env bash
# End-to-end verification of the ONE DOING TASK PER PROJECT rule against a running API.
# Usage:
#   BASE_URL=http://localhost:8080 ADMIN_TOKEN=... TASK_1_ID=... TASK_2_ID=... ./scripts/verify-concurrency.sh
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
: "${TOKEN_A:?Set TOKEN_A (Bearer JWT for Employee A or PM)}"
: "${TOKEN_B:?Set TOKEN_B (Bearer JWT for Employee B or PM)}"
: "${TASK_1_ID:?Set TASK_1_ID}"
: "${TASK_2_ID:?Set TASK_2_ID}"

echo "1) Firing simultaneous PATCH /status=DOING for Task 1 and Task 2..."
TMP1=$(mktemp)
TMP2=$(mktemp)
trap 'rm -f "$TMP1" "$TMP2"' EXIT

(curl -s -o "$TMP1" -w "%{http_code}" -X PATCH "$BASE_URL/api/tasks/$TASK_1_ID/status" \
  -H "Authorization: Bearer $TOKEN_A" \
  -H "Content-Type: application/json" \
  -d '{"status":"DOING","note":"Concurrent test A"}' > "${TMP1}.code") &

(curl -s -o "$TMP2" -w "%{http_code}" -X PATCH "$BASE_URL/api/tasks/$TASK_2_ID/status" \
  -H "Authorization: Bearer $TOKEN_B" \
  -H "Content-Type: application/json" \
  -d '{"status":"DOING","note":"Concurrent test B"}' > "${TMP2}.code") &

wait

C1=$(cat "${TMP1}.code")
C2=$(cat "${TMP2}.code")
rm -f "${TMP1}.code" "${TMP2}.code"

echo "Task 1 status HTTP: $C1"
echo "Task 2 status HTTP: $C2"

if { [[ "$C1" == "200" && "$C2" == "409" ]] || [[ "$C1" == "409" && "$C2" == "200" ]]; }; then
  echo "[PASS] Exactly one task succeeded (200) and the other was rejected (409 Conflict)."
else
  echo "[FAIL] Expected one 200 and one 409!"
  cat "$TMP1" || true
  cat "$TMP2" || true
  exit 1
fi
