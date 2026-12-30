#!/bin/sh
# Non-destructive first-boot schema initializer for empty PostgreSQL volumes only.
# PostgreSQL automatically skips /docker-entrypoint-initdb.d/* when connecting to an existing data volume.
set -eu

for f in /evolutions/1.sql /evolutions/2.sql /evolutions/3.sql /evolutions/4.sql; do
  if [ -f "$f" ]; then
    echo "Applying initial schema: $f"
    sed '/^# --- !Downs/,$d' "$f" \
      | sed '/^# --- !Ups/d' \
      | sed 's/;;/;/g' \
      | psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB"
  fi
done
