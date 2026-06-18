# Flash Sale Platform

Interview project with auth service and Docker Compose infrastructure.

## Prerequisites

- Java 21
- Maven 3.9+
- Docker & Docker Compose (recommended)

## Build

```bash
cd services/auth-service
mvn clean package -DskipTests
```

## Run with Docker Compose

```bash
cd environments
docker compose up --build -d
docker compose logs -f auth-service
docker compose down
```

Services:

| Service | URL / Port |
|---------|------------|
| Auth API | http://localhost:8081 |
| MariaDB | localhost:3306 (user/pass: `auth`/`auth`, db: `authdb`) |
| Redis | internal (used by auth-service) |

## Run locally (Maven)

Requires Redis on `localhost:6379`.

```bash
cd services/auth-service/auth-bootstrap
mvn spring-boot:run
```

Uses H2 in-memory DB and `application.yml` defaults.

## Auth API

Base URL: `http://localhost:8081`

All responses use the `ApiResponse` envelope:

```json
{
  "code": 200,
  "timestamp": "2026-06-17T06:11:52Z",
  "path": "/auth/login",
  "message": "OK",
  "data": { }
}
```

### Endpoints

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/auth/register` | No | Register with email or phone (`identifier` + `password`). Sends OTP (logged to console). |
| POST | `/auth/verify-otp` | No | Verify OTP. Returns access + refresh tokens. |
| POST | `/auth/login` | No | Login with verified account. Returns access + refresh tokens. |
| POST | `/auth/logout` | Bearer access token | Acknowledge logout (client discards token). |
| POST | `/auth/refresh` | No | Exchange refresh token for new token pair. |

### Example: Register → Verify → Login

```bash
curl -X POST http://localhost:8081/auth/register \
  -H "Content-Type: application/json" \
  -d '{"identifier":"user@example.com","password":"password123"}'

# OTP is printed in auth-service logs

curl -X POST http://localhost:8081/auth/verify-otp \
  -H "Content-Type: application/json" \
  -d '{"identifier":"user@example.com","otp":"123456"}'
```

### Tokens

| Token | TTL | Claim `typ` |
|-------|-----|-------------|
| Access | 1 hour | `access` |
| Refresh | 7 days | `refresh` |

### Rate limiting

Per-IP limits (Resilience4j `RateLimiter`, in-process per instance via shared `shared/rate-limit-spring`):

| Path | Limit / minute |
|------|----------------|
| `/auth/register` | 5 |
| `/auth/verify-otp` | 10 |
| `/auth/login` | 10 |
| `/auth/refresh` | 10 |
| `/auth/logout` | 30 |

Limits apply per JVM instance. For a cluster-wide cap, divide `limit-for-period` by expected instance count (e.g. global 15 / 3 instances = 5 per instance).

Exceeded limit returns `429` with `error_id: RateLimit001`.

### Error IDs (auth)

| error_id | HTTP | Meaning |
|----------|------|---------|
| Register001–002 | 400/409 | Register errors |
| VerifyOtp001–006 | 400/404/409 | OTP errors |
| LogIn001–004 | 400/404/403/401 | Login errors |
| Refresh001–003 | 400/404 | Refresh errors |
| Logout001–002 | 401 | Logout errors |
| Auth001–002 | 401 | JWT filter errors |
| RateLimit001 | 429 | Too many requests |

## HTTP client file

See [`http/auth.http`](http/auth.http) for ready-made requests.

## Architecture

Hexagonal (ports & adapters) with 4 Maven modules:

```
auth-bootstrap → auth-infrastructure → auth-application → auth-domain
```

## Design assumptions

- OTP delivery is mocked (console log).
- Register duplicate check uses Redis bitmap (probabilistic).
- Rate limits use Resilience4j (per-instance; tune `limit-for-period` for cluster size).
- JWTs remain valid until expiry; logout is client-side token discard.
- JWT secret in `application.yml` is for local dev only; use env vars in production.
