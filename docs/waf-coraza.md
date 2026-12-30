# Coraza WAF & OWASP CRS Configuration

Coraza runs as the edge reverse proxy in front of both the Angular SPA and Play Framework API using the official `ghcr.io/coreruleset/coraza-crs:caddy-alpine` image (`infra/coraza/Caddyfile`).

## Switching Modes (`On` vs. `DetectionOnly`)

Set `CORAZA_SECRULEENGINE` in `.env` and restart the WAF container:

```bash
# Blocking mode (production default)
CORAZA_SECRULEENGINE=On docker compose up -d waf

# Log-only tuning mode
CORAZA_SECRULEENGINE=DetectionOnly docker compose up -d waf
```

## Security Audit Logs

Audit events (4xx excluding 404, plus 5xx and rule matches) are written in JSON format to `/var/log/coraza/audit.log` inside the `waf_logs` Docker volume:

```bash
docker compose exec waf tail -f /var/log/coraza/audit.log
```

## Custom Exclusions

Narrow, documented rules live in `infra/coraza/rules.d/custom-exclusions.conf` to permit REST `PATCH` and `application/json` payloads and avoid false positives on Base64URL JWT `Authorization` headers.

## Controlled Verification

```bash
./scripts/test-waf.sh http://localhost:8080
```

> WAF inspection is defense-in-depth — it never replaces backend validation, Argon2id hashing, parameterized SQL, or RBAC authorization.
