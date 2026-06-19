# Flash Sale Platform

Maven monorepo with **auth-service** and **flash-sale-service**, runnable via Docker Compose without installing Java or databases locally.

## Prerequisites

**Recommended:** Docker and Docker Compose only.

**Optional (local JAR development):** Java 21, Maven 3.9+

## Quick start

```bash
cd environments
docker compose up -d --build
```

Reset database and volumes after schema changes:

```bash
docker compose down -v && docker compose up -d --build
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

## Build

From repo root:

```bash
mvn package -DskipTests -pl services/auth-service/auth-bootstrap,services/flash-sale-service/flash-sale-bootstrap -am
```

## Run locally without app containers (optional)

Start infrastructure only:

```bash
cd environments && docker compose up -d mariadb redis-master redis-replica redis-sentinel-1 redis-sentinel-2 redis-sentinel-3 rabbitmq
```

Build and run JARs:

```bash
mvn install -pl services/auth-service/auth-bootstrap,services/flash-sale-service/flash-sale-bootstrap -am -DskipTests

java -jar services/auth-service/auth-bootstrap/target/auth-bootstrap-0.0.1-SNAPSHOT.jar
java -jar services/flash-sale-service/flash-sale-bootstrap/target/flash-sale-bootstrap-0.0.1-SNAPSHOT.jar
```

Local `application.yml` connects to MariaDB `localhost:3306/ecommerce` and Redis Sentinel on `localhost:26379–26381` (master name `mymaster`). Apps discover the current Redis master via Sentinel; brief unavailability during failover is expected.

## Main APIs

All responses use the `ApiResponse` envelope (`code`, `timestamp`, `path`, `message`, `data`, optional `error` / `error_id`).

Detailed curl examples: [`doc/api.md`](doc/api.md)

### Auth service (`8081`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/auth/register` | No | Register with email or phone. Sends OTP (logged to console). |
| POST | `/auth/verify-otp` | No | Verify OTP. Returns access + refresh tokens. |
| POST | `/auth/login` | No | Login with verified account. Returns token pair. |
| POST | `/auth/refresh` | No | Exchange refresh token for new token pair. |
| POST | `/auth/logout` | Bearer JWT | Acknowledge logout (client discards token). |
| POST | `/auth/internal/balance/increment` | `X-Internal-Api-Key` | Credit verified user balance (MariaDB + Redis). |

Example register → verify:

```bash
curl -X POST http://localhost:8081/auth/register \
  -H "Content-Type: application/json" \
  -d '{"identifier":"user@example.com","password":"password123"}'

# OTP is printed in auth-service logs

curl -X POST http://localhost:8081/auth/verify-otp \
  -H "Content-Type: application/json" \
  -d '{"identifier":"user@example.com","otp":"123456"}'
```

| Token | TTL | Claim `typ` |
|-------|-----|-------------|
| Access | 1 hour | `access` |
| Refresh | 7 days | `refresh` |

### Flash sale service (`8082`)

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/flashsale/current` | No | Active slot catalog (stock from Redis). |
| POST | `/flashsale/purchase` | Bearer JWT | Reserve stock in Redis, persist order + outbox. |

Example:

```bash
curl http://localhost:8082/flashsale/current

curl -X POST http://localhost:8082/flashsale/purchase \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"productId":"11111111-1111-1111-1111-111111111101"}'
```

### Rate limiting

Per-IP limits (Resilience4j, per JVM instance via `shared/rate-limit-spring`):

| Service | Path | Limit / minute |
|---------|------|----------------|
| Auth | `/auth/register` | 5 |
| Auth | `/auth/verify-otp`, `/auth/login`, `/auth/refresh` | 10 |
| Auth | `/auth/logout` | 30 |
| Flash sale | `/flashsale/current` | 100 |
| Flash sale | `/flashsale/purchase` | 50 |

Exceeded limit returns `429` with `error_id: RateLimit001`.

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

- OTP delivery is mocked (console log in auth-service logs).
- Register duplicate check uses Redis bitmap (probabilistic).
- JWT logout is client-side token discard; tokens valid until expiry.
- JWT secret in config is for local dev only; use env vars in production.
- Auth and flash-sale share the same JWT secret in dev so one token works for purchase.
- Rate limits are per JVM instance; tune `limit-for-period` for cluster size.
- Purchase reserves stock and balance in Redis first; DB inventory sync is async via outbox + RabbitMQ.
- Redis runs as master + replica with 3 Sentinels; apps connect to Sentinel nodes, not the master directly.
- Brief Redis unavailability during Sentinel failover is expected; purchase returns unavailable, not oversell.
- On inventory sync failure after retries, message goes to DLQ and Redis reservation is compensated.
- `quantityAvailable` in catalog comes from Redis (`limit - sold`), not live DB inventory.

## Submission checklist

For reviewers ([`doc/enhancement.md`](doc/enhancement.md)):

- [ ] Source pushed to a **public** GitHub repository
- [ ] README describes how to build, run, main APIs, and design assumptions
- [ ] Reviewer can run the stack with `cd environments && docker compose up -d --build` only
