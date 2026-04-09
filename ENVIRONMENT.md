# Carshop env and secrets

This file documents the environment variables used by `carshop`.

## Required secrets (store in Secret Manager)

- `CARSHOP_DB_JDBC_URL`
  - Full JDBC URI in one value (Neon compatible), example format:
  - `jdbc:postgresql://<host>/<db>?user=<user>&password=<password>&sslmode=require&channelBinding=require`
  - Replaces split variables and avoids conflict with generic names.
- `JWT_PUBLIC_KEY`
  - RSA public key in Base64 used to validate access tokens.
  - Public key cryptographically, but operationally should still be managed as a secret/config.

## Non-secret environment variables

- `PORT` (default `8080`)
- `CATALOG_BASE_URL` (default `http://localhost:8081`)
- `CATALOG_GRAPHQL_PATH` (default `/graphql`)
- `CATALOG_CONNECT_TIMEOUT` (default `5s`)
- `CATALOG_READ_TIMEOUT` (default `10s`)
- `AUTH_BASE_URL` (default `http://localhost:8080`)
- `AUTH_ME_PATH` (default `/api/auth/me`)
- `AUTH_CONNECT_TIMEOUT` (default `5s`)
- `AUTH_READ_TIMEOUT` (default `10s`)
- `CARSHOP_SHIPPING_BASE_AMOUNT_CENTS` (default `14900`)
- `CARSHOP_SHIPPING_FREE_THRESHOLD_CENTS` (default `99900`)
- `CARSHOP_TAX_RATE_BPS` (default `1600`)

## Deprecated for carshop

These are no longer used by `carshop`:

- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
