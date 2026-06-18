# Step 3 — Redis Distributed Stock

Per-item stock totals live in Redis and are decremented atomically with HINCRBY inside a Lua script. All Flash Sale instances share one Redis cluster so concurrent purchases cannot oversell.

## Redis Key Model

| Key | Type | Field | Value | Purpose |
|-----|------|-------|-------|---------|
| `fs:slot:{slotId}:limit` | Hash | productId | max quantity | Configured cap per product |
| `fs:slot:{slotId}:sold` | Hash | productId | sold count | Incremented via HINCRBY on purchase |
| `fs:user:{yyyyMMdd}` | Hash | userId | productId | Daily one-purchase-per-user tracking |
| `fs:slot:{slotId}:warmed` | String | — | "1" | Idempotent warmup guard (SETNX) |

Remaining quantity for catalog API: `limit - sold` per productId.

## Slot Warmup

Before the first purchase in a slot, a scheduler pre-loads Redis from DB config.

```mermaid
flowchart TD
    Scheduler[SlotWarmupScheduler every 30s] --> Check{Active slot changed?}
    Check -->|no| Done[Skip]
    Check -->|yes| SETNX[SETNX fs:slot:id:warmed]
    SETNX -->|won| HSET[HSET limit hash from DB]
    HSET --> Zero[Zero sold hash]
    Zero --> Expire[EXPIRE keys slot duration + 24h buffer]
    SETNX -->|lost| Done
```

### Multi-instance warmup safety

Multiple instances may run the scheduler simultaneously. Only one wins SETNX on `fs:slot:{slotId}:warmed`; others skip. Warmup is idempotent.

### Editable TTL policy

| Key | TTL |
|-----|-----|
| limit, sold, warmed | slot end time + 24 hours |
| user daily hash | 48 hours |

## Atomic Purchase — Lua Script

All purchase decisions execute in a single Redis Lua script (atomic).

```lua
if redis.call('HEXISTS', KEYS[3], ARGV[2]) == 1 then return -1 end
local sold = tonumber(redis.call('HGET', KEYS[1], ARGV[1]) or '0')
local limit = tonumber(redis.call('HGET', KEYS[2], ARGV[1]) or '0')
if sold >= limit then return -2 end
redis.call('HINCRBY', KEYS[1], ARGV[1], 1)
redis.call('HSET', KEYS[3], ARGV[2], ARGV[1])
return 1
```

### Script inputs

| Param | Value |
|-------|-------|
| KEYS[1] | `fs:slot:{slotId}:sold` |
| KEYS[2] | `fs:slot:{slotId}:limit` |
| KEYS[3] | `fs:user:{yyyyMMdd}` |
| ARGV[1] | productId |
| ARGV[2] | userId |

### Return codes

| Code | Meaning | HTTP |
|------|---------|------|
| 1 | Reserved successfully | 200 |
| -1 | User already purchased today | 409 DAILY_LIMIT_REACHED |
| -2 | Product sold out | 409 SOLD_OUT |

## Purchase Sequence

```mermaid
sequenceDiagram
    participant FS as FlashSaleService
    participant G as GuavaCache
    participant R as Redis
    participant DB as MariaDB

    FS->>G: Get active slot + product metadata
    FS->>R: EVAL purchase-reserve.lua
    alt return -1
        FS-->>FS: Reject daily limit
    else return -2
        FS-->>FS: Reject sold out
    else return 1
        FS->>DB: INSERT flash_sale_orders PENDING
        Note over FS,DB: UNIQUE user_id + order_date as safety net
        FS-->>FS: Publish PurchaseEvent
    end
```

## Concurrency Guarantees

| Constraint | Mechanism |
|------------|-----------|
| No oversell | Lua atomically checks sold vs limit then HINCRBY |
| One purchase per user per day | HEXISTS on user daily hash before increment |
| Multi-instance correctness | All instances call same Redis Lua script |
| DB race safety | UNIQUE(user_id, order_date) on flash_sale_orders |

## DB Role

Redis handles real-time stock during the flash sale window. MariaDB persists orders after a successful Redis reserve.

| When | DB action |
|------|-----------|
| After Lua returns 1 | INSERT order with status PENDING |
| On duplicate user/day (Redis miss edge case) | UNIQUE constraint rejects insert |
| After inventory consumer | UPDATE order status to COMPLETED |

`flash_sale_products.available_quantity` in DB is not the hot-path counter during the sale; Redis is authoritative for live stock.

## Failure Modes (editable)

| Scenario | Behavior |
|----------|----------|
| Redis unavailable | Reject purchase with 503; do not fall back to DB row lock |
| Lua succeeds, DB insert fails | Release Redis reservation (compensating HINCRBY -1 + HDEL user) |
| Warmup missed | Lazy init on first purchase or scheduler retry |

## Related Steps

- Config loaded into Guava: [02-config-cache-guava.md](02-config-cache-guava.md)
- Inventory sync after purchase: [04-inventory-sync-options.md](04-inventory-sync-options.md)

## Prev / Next

- Prev: [02-config-cache-guava.md](02-config-cache-guava.md)
- Next: [04-inventory-sync-options.md](04-inventory-sync-options.md)
