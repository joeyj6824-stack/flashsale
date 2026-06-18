# Step 1 — Authenticated Purchase

Only authenticated users can purchase flash sale items.

## Scope

| Endpoint | Auth Required | Reason |
|----------|---------------|--------|
| `GET /flashsale/current` | No | Public catalog browsing |
| `POST /flashsale/purchase` | Yes | Must identify user for daily limit and order |

## Flow

```mermaid
sequenceDiagram
    participant C as Client
    participant A as AuthService
    participant FS as FlashSaleService

    C->>A: POST /auth/login
    Note over C,A: identifier + password
    A-->>C: accessToken (JWT, sub=userId)

    C->>FS: POST /flashsale/purchase
    Note over C,FS: Authorization: Bearer accessToken
    FS->>FS: Validate JWT signature and expiry
    FS->>FS: Extract userId from sub claim
    FS->>FS: Execute purchase with userId
    FS-->>C: 200 orderId or 4xx error

    C->>FS: POST /flashsale/purchase (no token)
    FS-->>C: 401 Unauthorized
```

## Design Decisions

### JWT validation in Flash Sale Service

Flash Sale Service validates the JWT locally using the same shared secret as Auth Service. No per-request call to Auth Service.

- **Stateless:** No server-side session store; any Flash Sale instance can validate any token.
- **Multi-instance safe:** No sticky sessions required.
- **userId from token only:** Never accept userId from request body or query params.

### Protected endpoint configuration

```
POST /flashsale/purchase  → requires valid Bearer token
GET  /flashsale/current   → permitAll
GET  /actuator/health       → permitAll
```

### Error responses

| Condition | HTTP | errorId |
|-----------|------|---------|
| Missing Bearer token | 401 | Auth001 |
| Invalid or expired token | 401 | Auth002 |
| Valid token, business rule failed | 409 | PurchaseError enum |

## Security Considerations

| Concern | Approach |
|---------|----------|
| Token tampering | HMAC signature validation with shared secret |
| Token expiry | Reject expired tokens (exp claim) |
| Sensitive data exposure | Return orderId and status only; no password or PII |
| Rate limiting | Resilience4j per-IP filter via `shared/rate-limit-spring` (in-process per instance) |
| API Gateway | Optional future layer for central auth and rate limiting |

## Editable Configuration

```yaml
auth:
  jwt:
    secret: ${AUTH_JWT_SECRET}   # must match auth-service
    issuer: flashsale-auth

security:
  protected-paths:
    - POST /flashsale/purchase
  public-paths:
    - GET /flashsale/current
```

## Related Steps

- Daily purchase limit enforcement: [03-redis-distributed-stock.md](03-redis-distributed-stock.md)
- Order persistence with userId: [00-overview.md](00-overview.md)

## Prev / Next

- Overview: [00-overview.md](00-overview.md)
- Next: [02-config-cache-guava.md](02-config-cache-guava.md)
