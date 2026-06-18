# Step 2 — Config Cache (Guava)

Flash sale slot configuration is warmed into a per-instance Guava cache to avoid hitting the database on every catalog and purchase request.
And avoid to serialize and deserialize

## What Is Cached

| Field | Source Table | Cached? |
|-------|--------------|---------|
| slotId, name, startTime, endTime | flash_sales | Yes |
| productId, salePrice, originalQuantity | flash_sale_products | Yes |
| remaining stock (sold count) | Redis | No — see step 03 |
| user balance | Redis | No — see step 03 |
| user purchase history | Redis + DB | No |

Source of truth for config remains the database. Guava is a read-through cache only.

## Cache Strategy

```mermaid
flowchart LR
    API[GET current / purchase] --> Guava[Guava LoadingCache]
    Guava -->|cache miss or refresh| DB[(flash_sales + flash_sale_products)]
    Guava -->|enrich stock and balance| Redis[(Redis sold/limit/balance hashes)]
```

### Guava configuration (editable)

| Parameter | Default | Notes |
|-----------|---------|-------|
| Cache type | LoadingCache | Auto-load on miss |
| Refresh policy | refreshAfterWrite(30s) | Stale-while-revalidate |
| Max entries | 10 | One active slot + near-future slots |
| Load function | Query DB for active slot by current time | |

### What refreshAfterWrite means

- First request after 30s triggers async reload; other requests still get the previous value.
- Avoids thundering herd on DB compared to expireAfterWrite.
- Config staleness up to ~30s is acceptable for catalog metadata (prices, product list).

## Multi-Instance Behavior

Each Flash Sale instance maintains its own Guava cache.

| Concern | Is instance-local OK? | Reason |
|---------|----------------------|--------|
| Slot metadata (products, prices) | Yes | Same DB data on all instances; brief staleness tolerable |
| Stock counts | No | Must use shared Redis (step 03) |
| User balance | No | Must use shared Redis (step 03) |
| Purchase decisions | No | Must use shared Redis Lua script (step 03) |
| JWT validation | Yes | Stateless; secret shared across instances |

This satisfies the NFR: *avoid instance-local state for purchase correctness*, while allowing local cache for read-heavy config.

## Slot Transition and Warmup Coordination

```mermaid
sequenceDiagram
    participant S as SlotWarmupScheduler
    participant DB as MariaDB
    participant G as GuavaCache
    participant R as Redis

    loop every 30s on any instance
        S->>DB: Find slot becoming active + user balances
        alt new slot detected
            S->>R: Warmup limit/sold/balance hashes (SETNX guard)
            S->>G: Invalidate / refresh cache
        end
    end
```

When a new slot becomes active:

1. Scheduler (any instance) loads config and user balances from DB.
2. Redis warmup runs (step 03) with idempotent SETNX guard.
3. Guava cache invalidates or reloads on next access.

## What Guava Does NOT Do

- Does not store or decrement stock or balance.
- Does not enforce daily user limit.
- Does not replace DB for config management (admin changes still go to DB).

## Editable Decisions

| Decision | Current | Alternatives |
|----------|---------|--------------|
| Refresh interval | 30 seconds | 10s (fresher), 60s (less DB load) |
| Cache scope | Active slot only | Pre-load next upcoming slot |
| Invalidation on admin edit | Wait for refresh | Pub/Sub broadcast to all instances |
| Distributed config cache | Guava (local) | Redis cache (shared, adds latency) |

## Performance Impact

| Path | Without Guava | With Guava |
|------|---------------|------------|
| GET /flashsale/current | DB query every request | Guava hit + Redis stock read |
| POST /flashsale/purchase | DB query for slot validation | Guava hit + Redis Lua |

Supports 500 TPS NFR by keeping the hot read path off the database.

## Related Steps

- Redis stock and warmup: [03-redis-distributed-stock.md](03-redis-distributed-stock.md)
- Auth guard before purchase: [01-authenticated-purchase.md](01-authenticated-purchase.md)

## Prev / Next

- Prev: [01-authenticated-purchase.md](01-authenticated-purchase.md)
- Next: [03-redis-distributed-stock.md](03-redis-distributed-stock.md)
