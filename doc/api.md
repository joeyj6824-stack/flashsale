# API curl guide

Manual HTTP examples for **auth-service** (`8081`) and **flash-sale-service** (`8082`).

## Start the stack

From repo root:

```bash
cd environments
docker compose up -d --build
```

| Service | URL |
|---------|-----|
| Auth | `http://localhost:8081` |
| Flash sale | `http://localhost:8082` |
| MariaDB | `localhost:3306` (db: `ecommerce`, user/pass: `ecommerce`) |
| Redis Sentinel (host) | `localhost:26379`, `26380`, `26381` (master name: `mymaster`) |
| Redis master (debug) | `localhost:6380` |

Reset database after schema changes:

```bash
docker compose down -v && docker compose up -d --build
```

Optional: install `jq` for pretty JSON output (`brew install jq`).

---

## Auth service (`8081`)

### Register

```bash
curl -s -X POST http://localhost:8081/auth/register \
  -H "Content-Type: application/json" \
  -d '{"identifier":"user@example.com","password":"password123"}' | jq
```

### Verify OTP

OTP is logged by auth-service (see container logs):

```bash
docker compose -f environments/docker-compose.yml logs auth-service | grep "OTP for"
```

```bash
curl -s -X POST http://localhost:8081/auth/verify-otp \
  -H "Content-Type: application/json" \
  -d '{"identifier":"user@example.com","otp":"092120"}' | jq
```

Response `data.accessToken` and `data.refreshToken` are the JWT pair.

### Login

```bash
curl -s -X POST http://localhost:8081/auth/login \
  -H "Content-Type: application/json" \
  -d '{"identifier":"user@example.com","password":"password123"}' | jq
```

Save access token:

```bash
export TOKEN=$(curl -s -X POST http://localhost:8081/auth/login \
  -H "Content-Type: application/json" \
  -d '{"identifier":"user@example.com","password":"password123"}' | jq -r '.data.accessToken')

echo "$TOKEN"
```

### Refresh token

```bash
export REFRESH_TOKEN="<refresh-token-from-login>"

curl -s -X POST http://localhost:8081/auth/refresh \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\":\"$REFRESH_TOKEN\"}" | jq
```

### Logout

Requires Bearer token:

```bash
curl -s -X POST http://localhost:8081/auth/logout \
  -H "Authorization: Bearer $TOKEN" | jq
```

### Internal balance increment (admin)

Credits a **verified** user's balance in MariaDB (`user_balances`) and Redis (`fs:user:balance`). Requires internal API key header — **not** a user JWT:

```bash
export INTERNAL_API_KEY=dev-internal-api-key
```

After pulling new code, rebuild auth-service: `docker compose up -d --build auth-service`.

User must complete `verify-otp` first (`verified = true`). Unverified users get `409 Balance003`.

```bash
export INTERNAL_API_KEY=dev-internal-api-key
export USER_ID="b78ecf93-7801-4ca2-a719-0e81a6dec3c3"

curl -s -X POST http://localhost:8081/auth/internal/balance/increment \
  -H "Content-Type: application/json" \
  -H "X-Internal-Api-Key: $INTERNAL_API_KEY" \
  -d "{\"userId\":\"$USER_ID\",\"amount\":500.00,\"currency\":\"VND\"}" | jq
```

Example success `data`:

```json
{
  "userId": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
  "balance": 500.00,
  "currency": "VND"
}
```

| HTTP | error_id | Meaning |
|------|----------|---------|
| 401 | Internal001 | Missing or invalid `X-Internal-Api-Key` |
| 400 | Balance001 | Invalid userId or amount |
| 404 | Balance002 | User not found |
| 409 | Balance003 | User not verified (complete OTP first) |

---

## Flash sale service (`8082`)

### Get current catalog (no auth)

```bash
curl -s http://localhost:8082/flashsale/current | jq
```

Example success `data`:

```json
[
  {
    "productId": "11111111-1111-1111-1111-111111111101",
    "name": "Flash Phone",
    "price": 99.99,
    "quantityAvailable": 50
  }
]
```

`quantityAvailable` comes from Redis (`limit - sold`), not the database.

### Purchase (auth required)

```bash
export TOKEN="eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJiNzhlY2Y5My03ODAxLTRjYTItYTcxOS0wZTgxYTZkZWMzYzMiLCJ0eXAiOiJhY2Nlc3MiLCJpYXQiOjE3ODE3NzY5NjEsImV4cCI6MTc4MTc4MDU2MX0.B_OuBdzKJoc2anPG6QqfxVJng9t3crNfGqnag9Eic24"

curl -s -X POST http://localhost:8082/flashsale/purchase \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"productId":"11111111-1111-1111-1111-111111111101"}' | jq
```

Example success `data`:

```json
{
  "orderId": "2653be9f-713b-47b1-907b-7d9705e7137c",
  "status": "PENDING"
}
```

---

## Seed data (flash sale)

| Item | ID | Notes |
|------|-----|-------|
| Flash Phone | `11111111-1111-1111-1111-111111111101` | Price 99.99, stock 50 |
| Flash Earbuds | `11111111-1111-1111-1111-111111111102` | Price 19.99, stock 100 |
| User A balance | `aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa` | 500.00 VND |
| User B balance | `bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb` | 10.00 VND |

Seed users exist in `user_balances` only (not in `users`), so auth login does not work for them. Use the JWT shortcut below for quick purchase tests.

### JWT for seeded user A (500 VND)

Auth and flash-sale share the same JWT secret. This mints a token for user `aaaaaaaa-...`:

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
```

Then purchase:

```bash
curl -s -X POST http://localhost:8082/flashsale/purchase \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"productId":"11111111-1111-1111-1111-111111111101"}' | jq
```

User B (`bbbbbbbb-...`, 10 VND) can buy Earbuds (19.99) but not Phone (99.99).

---

## Purchase error codes (flash sale)

| HTTP | error_id | Meaning |
|------|----------|---------|
| 401 | Auth001 / Auth002 | Missing or invalid JWT |
| 409 | Purchase001 | No active flash sale slot |
| 409 | Purchase002 | Product not in active slot |
| 409 | Purchase003 | Daily limit (1 purchase per user per day) |
| 409 | Purchase004 | Sold out |
| 409 | Purchase005 | Insufficient balance |
| 503 | Purchase006 | Redis unavailable |
| 429 | RateLimit001 | Rate limit exceeded |

---

## End-to-end flow

```bash
# 1. Catalog
curl -s http://localhost:8082/flashsale/current | jq

# 2. Register + verify (get USER_ID from JWT sub or DB)
curl -s -X POST http://localhost:8081/auth/register \
  -H "Content-Type: application/json" \
  -d '{"identifier":"buyer@example.com","password":"password123"}' | jq

# OTP from logs, then verify → get TOKEN and USER_ID from data.accessToken payload (sub)

# 3. Credit balance (verified user only)
curl -s -X POST http://localhost:8081/auth/internal/balance/increment \
  -H "Content-Type: application/json" \
  -H "X-Internal-Api-Key: dev-internal-api-key" \
  -d "{\"userId\":\"$USER_ID\",\"amount\":500.00}" | jq

# 4. Purchase
curl -s -X POST http://localhost:8082/flashsale/purchase \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"productId":"11111111-1111-1111-1111-111111111101"}' | jq

# 5. Confirm stock dropped
curl -s http://localhost:8082/flashsale/current | jq
```

---

## Run services locally (without Docker app containers)

Start infra only:

```bash
cd environments && docker compose up -d mariadb redis-master redis-replica redis-sentinel-1 redis-sentinel-2 redis-sentinel-3
```

Build and run JARs:

```bash
mvn install -pl services/auth-service/auth-bootstrap,services/flash-sale-service/flash-sale-bootstrap -am -DskipTests

java -jar services/auth-service/auth-bootstrap/target/auth-bootstrap-0.0.1-SNAPSHOT.jar
java -jar services/flash-sale-service/flash-sale-bootstrap/target/flash-sale-bootstrap-0.0.1-SNAPSHOT.jar
```

Local `application.yml` connects to MariaDB `localhost:3306/ecommerce` and Redis Sentinel on `localhost:26379–26381`.
