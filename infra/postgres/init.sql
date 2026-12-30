-- Ensure pgcrypto is available for gen_random_uuid() on all PostgreSQL versions
CREATE EXTENSION IF NOT EXISTS pgcrypto;
