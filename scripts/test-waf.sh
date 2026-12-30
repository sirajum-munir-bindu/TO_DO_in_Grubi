#!/usr/bin/env bash
# Controlled Coraza WAF verification script (run only against your local/staging WAF!)
set -euo pipefail

BASE_URL="${1:-http://localhost:8080}"
PASS=0
FAIL=0

check_blocked() {
  local label="$1"
  local url="$2"
  local status
  status=$(curl -s -o /dev/null -w "%{http_code}" --max-time 5 "$url" || true)
  status="${status:-000}"
  if [[ "$status" == "403" ]]; then
    echo "[PASS] $label -> HTTP $status (blocked by Coraza WAF)"
    PASS=$((PASS + 1))
  else
    echo "[FAIL] $label -> HTTP $status (expected 403)"
    FAIL=$((FAIL + 1))
  fi
}

echo "Testing Coraza WAF at $BASE_URL ..."

# 1. Normal health request should succeed
HEALTH_STATUS=$(curl -s -o /dev/null -w "%{http_code}" --max-time 5 "$BASE_URL/health/live" || true)
HEALTH_STATUS="${HEALTH_STATUS:-000}"
if [[ "$HEALTH_STATUS" == "200" ]]; then
  echo "[PASS] Normal health check -> HTTP 200"
  PASS=$((PASS + 1))
else
  echo "[FAIL] Normal health check -> HTTP $HEALTH_STATUS (expected 200)"
  FAIL=$((FAIL + 1))
fi

# 2. SQL Injection probe
check_blocked "SQLi query probe" "$BASE_URL/api/projects?search=%27%20OR%201%3D1--"

# 3. Cross-Site Scripting (XSS) probe
check_blocked "XSS query probe" "$BASE_URL/api/projects?search=%3Cscript%3Ealert(1)%3C%2Fscript%3E"

# 4. Path traversal probe
check_blocked "Path traversal probe" "$BASE_URL/api/projects?search=..%2F..%2Fetc%2Fpasswd"

echo "----------------------------------------"
echo "WAF checks passed: $PASS | failed: $FAIL"
[[ $FAIL -eq 0 ]]
