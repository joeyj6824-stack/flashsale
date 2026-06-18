# Step 3 — Redis Distributed Stock and Balance

Per-item stock totals and user balances live in Redis and are updated atomically with HINCRBY inside a Lua script. All Flash Sale instances share one Redis cluster so concurrent purchases cannot oversell, double-charge, or bypass the daily limit.

## Redis Key Model

| Key | Type | Field | Value | Purpose |
|-----|------|-------|-------|---------|
| `fs:slot:{slotId}:limit` | Hash | productId | max quantity | Configured cap per product (read on purchase) |
| `fs:slot:{slotId}:sold` | Hash | productId | sold count | HINCRBY +1 on purchase |
| `fs:user:{yyyyMMdd}` | Hash | userId | productId | Daily one-purchase-per-user flag (HSET) |
| `fs:user:balance` | Hash | userId | balance (minor units) | Hot-path wallet; HINCRBY -price on purchase |
| `fs:slot:{slotId}:warmed` | String | — | "1" | Idempotent warmup guard (SETNX) |

Remaining quantity for catalog API: `limit - sold` per productId.

Stock is modeled as **increment sold** (not decrement remaining). Equivalent: `remaining = limit - sold`.

Daily limit uses **HEXISTS + HSET** (binary flag for one purchase per day), not HINCRBY.

Balance uses integer minor units (e.g. cents) in Redis to avoid floating-point in Lua.

## Slot Warmup

Before the first purchase in a slot, a scheduler pre-loads Redis from DB config and user balances.

```mermaid
flowchart TD
    Scheduler[SlotWarmupScheduler every 30s] --> Check{Active slot changed?}
    Check -->|no| Done[Skip]
    Check -->|yes| SETNX[SETNX fs:slot:id:warmed]
    SETNX -->|won| HSET[HSET limit hash from DB]
    HSET --> Zero[Zero sold hash]
    Zero --> Balance[HSET user balance hash from DB]
    Balance --> Expire[EXPIRE keys slot duration + 24h buffer]
    SETNX -->|lost| Done
```

### Multi-instance warmup safety

Multiple instances may run the scheduler simultaneously. Only one wins SETNX on `fs:slot:{slotId}:warmed`; others skip. Warmup is idempotent.

### Editable TTL policy

| Key | TTL |
|-----|-----|
| limit, sold, warmed | slot end time + 24 hours |
| user daily hash | 48 hours |
| user balance hash | no expiry (or refresh on admin top-up) |

DB `user_balances` reconciliation is deferred; Redis is authoritative on the hot path during flash sale.

## Atomic Purchase — Lua Script

All purchase decisions execute in a single Redis Lua script (atomic).

```lua
if redis.call('HEXISTS', KEYS[3], ARGV[2]) == 1 then return -1 end
local sold = tonumber(redis.call('HGET', KEYS[1], ARGV[1]) or '0')
local limit = tonumber(redis.call('HGET', KEYS[2], ARGV[1]) or '0')
if sold >= limit then return -2 end
local balance = tonumber(redis.call('HGET', KEYS[4], ARGV[2]) or '0')
local price = tonumber(ARGV[3])
if balance < price then return -3 end
redis.call('HINCRBY', KEYS[1], ARGV[1], 1)
redis.call('HINCRBY', KEYS[4], ARGV[2], -price)
redis.call('HSET', KEYS[3], ARGV[2], ARGV[1])
return 1
```

### Script inputs

| Param | Value |
|-------|-------|
| KEYS[1] | `fs:slot:{slotId}:sold` |
| KEYS[2] | `fs:slot:{slotId}:limit` |
| KEYS[3] | `fs:user:{yyyyMMdd}` |
| KEYS[4] | `fs:user:balance` |
| ARGV[1] | productId |
| ARGV[2] | userId |
| ARGV[3] | salePrice in minor units (from Guava cache) |

### Return codes

| Code | Meaning | HTTP |
|------|---------|------|
| 1 | Reserved successfully | 200 |
| -1 | User already purchased today | 409 DAILY_LIMIT_REACHED |
| -2 | Product sold out | 409 SOLD_OUT |
| -3 | Insufficient balance | 409 INSUFFICIENT_BALANCE |

## Purchase Sequence

```mermaid
sequenceDiagram
    participant FS as FlashSaleService
    participant G as GuavaCache
    participant R as Redis
    participant DB as MariaDB

    FS->>G: Get active slot + salePrice
    FS->>R: EVAL purchase-reserve.lua
    alt return -1
        FS-->>FS: Reject daily limit
    else return -2
        FS-->>FS: Reject sold out
    else return -3
        FS-->>FS: Reject insufficient balance
    else return 1
        FS->>DB: INSERT flash_sale_orders + purchase_outbox PENDING
        Note over FS,DB: Same txn; UNIQUE user_id + order_date as safety net
        FS-->>C: 200 purchaseId
        Note over FS: Outbox relay publishes order.created async
    end
```

## Concurrency Guarantees

| Constraint | Mechanism |
|------------|-----------|
| No oversell | Lua checks sold vs limit then HINCRBY sold +1 |
| One purchase per user per day | HEXISTS on user daily hash before reserve |
| Sufficient balance | HGET balance, compare price, HINCRBY balance -price |
| Multi-instance correctness | All instances call same Redis Lua script |
| DB race safety | UNIQUE(user_id, order_date) on flash_sale_orders |

## DB Role

Redis handles real-time stock and balance during the flash sale window. MariaDB persists orders after a successful Redis reserve.

| When | DB action |
|------|-----------|
| After Lua returns 1 | INSERT order + `purchase_outbox` (`status=PENDING`) in one txn |
| On duplicate user/day (Redis miss edge case) | UNIQUE constraint rejects insert |
| Outbox relay publishes | UPDATE outbox `status=PUBLISHED` |
| After inventory consumer ack | UPDATE outbox `status=COMPLETED` |
| Consumer DLQ / permanent failure | UPDATE outbox `status=FAILED`; compensate Redis sold -1 |
| Balance sync | Consumer deducts `user_balances`; Redis is hot-path authority |

`flash_sale_products.available_quantity` in DB is not the hot-path counter during the sale; Redis is authoritative for live stock.

## Failure Modes (editable)

| Scenario | Behavior |
|----------|----------|
| Redis unavailable | Reject purchase with 503; do not fall back to DB row lock |
| Lua succeeds, DB insert fails | Compensate: HINCRBY sold -1, HINCRBY balance +price, HDEL user daily |
| Warmup missed | Lazy init on first purchase or scheduler retry |
| Balance missing in Redis | Treat as 0 or reject; lazy-load from DB on first purchase (editable) |

## Related Steps

- Config loaded into Guava: [02-config-cache-guava.md](02-config-cache-guava.md)
- Inventory sync after purchase: [04-inventory-sync-options.md](04-inventory-sync-options.md)

## Prev / Next

- Prev: [02-config-cache-guava.md](02-config-cache-guava.md)
- Next: [04-inventory-sync-options.md](04-inventory-sync-options.md)
