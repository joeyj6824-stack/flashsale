# Flash Sale Platform

Maven monorepo with **auth-service** and **flash-sale-service**, runnable via Docker Compose without installing Java or databases locally.

## Prerequisites

**Recommended:** Docker and Docker Compose only.

**Optional (local JAR development):** Java 21, Maven 3.9+

**Optional:** `jq` for pretty JSON (`brew install jq`).

## Quick start

```bash
cd environments
docker compose up -d --build
```

Wait ~30 seconds for health checks before testing.

### Fresh start (wipe everything)

```bash
cd environments
docker compose down -v --remove-orphans
docker compose up -d --build
```

| Service | URL / Port |
|---------|------------|
| Auth API | http://localhost:8081 |
| Flash sale API | http://localhost:8082 |
| Swagger (auth) | http://localhost:8081/swagger-ui/index.html |
| Swagger (flash-sale) | http://localhost:8082/swagger-ui/index.html |
| MariaDB | localhost:3306 — db `ecommerce`, user/pass `ecommerce` |
| Redis Sentinel (host) | `localhost:26379`, `26380`, `26381` (master name: `mymaster`) |
| Redis master (debug) | localhost:6380 |
| RabbitMQ AMQP | localhost:5672 |
| RabbitMQ management UI | http://localhost:15672 (guest/guest) |

View logs:

```bash
docker compose logs -f auth-service flash-sale-service
```

Stop:

```bash
docker compose down
```

## Quick test walkthrough

Copy-paste these steps in order from **repo root**.

```bash
export EMAIL="interviewer@example.com"
export PASSWORD="password123"
export PRODUCT_ID="11111111-1111-1111-1111-111111111101"
```

### Step 1 — Register

Credits **10,000,000 VND** to MariaDB and Redis automatically.

```bash
curl -s -X POST http://localhost:8081/auth/register \
  -H "Content-Type: application/json" \
  -d "{\"identifier\":\"$EMAIL\",\"password\":\"$PASSWORD\"}" | jq
```

Expected: `code: 200`, `data.message: "OTP sent"`.

### Step 2 — Verify OTP (from Docker logs)

OTP format: `OTP for interviewer@example.com: 123456`

```bash
docker compose -f environments/docker-compose.yml logs auth-service | grep "OTP for $EMAIL" | tail -1
```

Or follow logs live:

```bash
docker compose -f environments/docker-compose.yml logs -f auth-service
```

Verify and save tokens (OTP is single-use):

```bash
export OTP="123456"

VERIFY_RESPONSE=$(curl -s -X POST http://localhost:8081/auth/verify-otp \
  -H "Content-Type: application/json" \
  -d "{\"identifier\":\"$EMAIL\",\"otp\":\"$OTP\"}")

echo "$VERIFY_RESPONSE" | jq

export TOKEN=$(echo "$VERIFY_RESPONSE" | jq -r '.data.accessToken')
export REFRESH_TOKEN=$(echo "$VERIFY_RESPONSE" | jq -r '.data.refreshToken')
```

If verify fails with `VerifyOtp006`, register again with a new `EMAIL`.

### Step 3 — Purchase

```bash
PURCHASE_RESPONSE=$(curl -s -X POST http://localhost:8082/flashsale/purchase \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"productId\":\"$PRODUCT_ID\"}")

echo "$PURCHASE_RESPONSE" | jq

export ORDER_ID=$(echo "$PURCHASE_RESPONSE" | jq -r '.data.orderId')
```

### Step 3b — Track order status

Poll until `status` becomes `COMPLETED` (or `FAILED` on sync error):

```bash
curl -s http://localhost:8082/flashsale/orders/$ORDER_ID \
  -H "Authorization: Bearer $TOKEN" | jq
```

### Step 4 — Get current catalog

```bash
curl -s http://localhost:8082/flashsale/current | jq
```

`quantityAvailable` should drop by 1 after purchase.

### Step 5 — Logout, login, refresh

```bash
curl -s -X POST http://localhost:8081/auth/logout \
  -H "Authorization: Bearer $TOKEN" | jq

LOGIN_RESPONSE=$(curl -s -X POST http://localhost:8081/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"identifier\":\"$EMAIL\",\"password\":\"$PASSWORD\"}")

export TOKEN=$(echo "$LOGIN_RESPONSE" | jq -r '.data.accessToken')
export REFRESH_TOKEN=$(echo "$LOGIN_RESPONSE" | jq -r '.data.refreshToken')

curl -s -X POST http://localhost:8081/auth/refresh \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\":\"$REFRESH_TOKEN\"}" | jq
```

## Main APIs

All responses use the `ApiResponse` envelope (`code`, `timestamp`, `path`, `message`, `data`, optional `error` / `error_id`).

### Auth service (`8081`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/auth/register` | No | Register with email or phone. OTP logged to console. Credits **10,000,000 VND**. |
| POST | `/auth/verify-otp` | No | Verify OTP. Returns access + refresh tokens. |
| POST | `/auth/login` | No | Login with verified account. Returns token pair. |
| POST | `/auth/refresh` | No | Exchange refresh token for new token pair. |
| POST | `/auth/logout` | Bearer JWT | Acknowledge logout (client discards token). |
| POST | `/auth/internal/balance/increment` | `X-Internal-Api-Key` | Optional top-up for verified users. |

| Token | TTL | Claim `typ` |
|-------|-----|-------------|
| Access | 1 hour | `access` |
| Refresh | 7 days | `refresh` |

Login returns `401` for both unknown user and wrong password (no enumeration).

Internal balance errors: `Internal001` (401), `Balance001` (400), `Balance002` (404), `Balance003` (409 unverified).

### Flash sale service (`8082`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/flashsale/current` | No | Active slot catalog (stock from Redis). |
| POST | `/flashsale/purchase` | Bearer JWT | Reserve stock in Redis, persist order + outbox. |
| GET | `/flashsale/orders/{orderId}` | Bearer JWT | Poll order status (`PENDING` → `COMPLETED` / `FAILED`). |

Purchase errors: `Auth001/002` (401), `Purchase001–007` (409/503), `Order001` (404), `RateLimit001` (429).

### Rate limiting

Per-IP limits (Resilience4j, per JVM instance):

| Service | Path | Limit / minute |
|---------|------|----------------|
| Auth | `/auth/register` | 5 |
| Auth | `/auth/verify-otp`, `/auth/login`, `/auth/refresh` | 10 |
| Auth | `/auth/logout` | 30 |
| Flash sale | `/flashsale/current` | 100 |
| Flash sale | `/flashsale/purchase` | 50 |
| Flash sale | `/flashsale/orders/*` | 60 |

## Build

From repo root:

```bash
mvn package -DskipTests -pl services/auth-service/auth-bootstrap,services/flash-sale-service/flash-sale-bootstrap -am
```

## Run locally without app containers (optional)

```bash
cd environments && docker compose up -d mariadb redis-master redis-replica redis-sentinel-1 redis-sentinel-2 redis-sentinel-3 rabbitmq

mvn install -pl services/auth-service/auth-bootstrap,services/flash-sale-service/flash-sale-bootstrap -am -DskipTests

java -jar services/auth-service/auth-bootstrap/target/auth-bootstrap-0.0.1-SNAPSHOT.jar
java -jar services/flash-sale-service/flash-sale-bootstrap/target/flash-sale-bootstrap-0.0.1-SNAPSHOT.jar
```

Local `application.yml` uses MariaDB `localhost:3306/ecommerce` and Redis Sentinel on `localhost:26379–26381`.

## Appendix — Quick purchase without register

Seed user IDs have balance but no auth account. Mint a JWT for user A (`500 VND`):

```bash
export TOKEN=$(python3 -c "
import base64, hashlib, hmac, json, time
secret = b'vsCFFSi6qbfXykLqVA61tTbvL/qvMtR14JvOfTFrNrE='
def b64url(data):
    return base64.urlsafe_b64encode(data).rstrip(b'=').decode()
header = b64url(json.dumps({'alg':'HS256','typ':'JWT'}, separators=(',',':')).encode())
now = int(time.time())
payload = b64url(json.dumps({'sub':'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa','typ':'access','iat':now,'exp':now+3600}, separators=(',',':')).encode())
msg = f'{header}.{payload}'.encode()
sig = b64url(hmac.new(secret, msg, hashlib.sha256).digest())
print(f'{header}.{payload}.{sig}')
")

curl -s -X POST http://localhost:8082/flashsale/purchase \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"productId":"11111111-1111-1111-1111-111111111101"}' | jq
```

| Product | ID | Price / stock |
|---------|-----|---------------|
| Flash Phone | `11111111-1111-1111-1111-111111111101` | 99.99 / 50 |
| Flash Earbuds | `11111111-1111-1111-1111-111111111102` | 19.99 / 100 |

## Proactive extensions

Beyond baseline auth, this project adds:

- **Flash sale service** — Redis Sentinel HA, Lua atomic stock reserve, daily user quota, Guava config cache
- **Transactional outbox** — `order.created` via RabbitMQ, inventory sync consumer, DLQ compensation
- **Internal balance API** — credit user balances for purchase testing
- **Shared rate-limit module** — reusable Resilience4j filter for both services
- **Swagger UI** — springdoc OpenAPI on both services

## Architecture

Hexagonal (ports and adapters), DDD-style modules per service:

```text
interview/
├── shared/kernel
├── shared/rate-limit-spring
├── services/auth-service/
│   auth-bootstrap → auth-infrastructure → auth-application → auth-domain
└── services/flash-sale-service/
    flash-sale-bootstrap → flash-sale-infrastructure → flash-sale-application → flash-sale-domain
```

More detail: [`doc/project-structure.md`](doc/project-structure.md), [`doc/design/flash-sale/00-overview.md`](doc/design/flash-sale/00-overview.md)

Ready-made HTTP requests: [`http/auth.http`](http/auth.http)

## Design assumptions

### Authentication

- OTP delivery is mocked (console log in auth-service logs); OTP is BCrypt-hashed at rest in the database.
- New users receive **10,000,000 VND** in MariaDB and Redis on register (`auth.register.initial-balance`).
- Register duplicate check uses Redis bitmap (probabilistic).
- Logout is stateless JWT: `POST /auth/logout` validates the access token; the client discards tokens; there is no server-side revocation.
- Login returns `401 INVALID_CREDENTIALS` for both unknown users and wrong passwords (no user enumeration).
- JWT secret in config is for local dev only; use env vars in production.
- Auth and flash-sale share the same JWT secret in dev so one token works for purchase.

### Rate limiting

- Resilience4j rate limits are enforced per JVM instance (not cluster-wide).
- For a global cap across N instances, set `limit-for-period` to `global_limit / N`.

### Flash sale catalog vs purchase

- **Catalog** (`GET /flashsale/current`): product slot config is loaded from MariaDB via Guava cache (`refreshAfterWrite` ~30s). DB product-info changes appear in the catalog within ~30 seconds.
- **Purchase hot path**: Redis holds distributed stock (`limit`, `sold`, balance, daily quota). Slot limits are set once at slot warmup; mid-slot limit changes require clearing Redis warmup keys or waiting for the next slot.
- `quantityAvailable` in the catalog API comes from Redis (`limit - sold`), not live DB `available_quantity`.

### Purchase and inventory sync

- Purchase flow: Redis Lua atomic reserve → DB order + outbox (same transaction) → RabbitMQ `order.created` → `InventorySyncService` updates `products.global_quantity`, `flash_sale_products.available_quantity`, and `user_balances`.
- Daily purchase quota is one product per user per day (`daily-limit: 1`), enforced in Redis Lua and backed by DB `uq_flash_sale_orders_user_day`.
- On inventory sync failure after retries, the message goes to DLQ and the Redis reservation is compensated.

### Infrastructure

- Redis runs as master + replica with 3 Sentinels; apps connect to Sentinel nodes, not the master directly.
- Brief Redis unavailability during Sentinel failover is expected; purchase returns unavailable, not oversell.

## Submission checklist

For reviewers ([`doc/enhancement.md`](doc/enhancement.md)):

- [ ] Source pushed to a **public** GitHub repository
- [ ] README describes how to build, run, main APIs, and design assumptions
- [ ] Reviewer can run the stack with `cd environments && docker compose up -d --build` only
