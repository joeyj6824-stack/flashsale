# Flash Sale System Design — Overview

Modular system design for the flash sale platform. Each step is a separate document so you can edit one concern without touching the rest.

## References

| Doc | Purpose |
|-----|---------|
| [flash_sale_criteria.md](../../flash_sale_criteria.md) | Business rules and constraints |
| [Functional and Non-Functional Requirements.md](../../Functional%20and%20Non-Functional%20Requirements.md) | Full FR/NFR |
| [High-Level Design_ FlashSale Service.md](../../High-Level%20Design_%20FlashSale%20Service.md) | Schema, APIs, architecture |
| [flash-sale-implementation.md](../../flash-sale-implementation.md) | Implementation guide |

## Design Steps

| Step | Document | Concern |
|------|----------|---------|
| 1 | [01-authenticated-purchase.md](01-authenticated-purchase.md) | JWT auth guard on purchase |
| 2 | [02-config-cache-guava.md](02-config-cache-guava.md) | Guava config cache, multi-instance |
| 3 | [03-redis-distributed-stock.md](03-redis-distributed-stock.md) | Redis HINCRBY, Lua, slot warmup, balance |
| 4 | [04-inventory-sync-options.md](04-inventory-sync-options.md) | Redis List vs RabbitMQ vs Kafka |
| 5 | [05-inventory-consumer.md](05-inventory-consumer.md) | Outbox relay, idempotent inventory consumer, compensation |

## Service Boundaries

| Service | Port | Responsibility |
|---------|------|----------------|
| Auth Service | 8081 | Register, login, logout, OTP, JWT issuance |
| Flash Sale Service | 8082 | Slot config, catalog, purchase, order persistence |
| Inventory Service | 8083 | Global product inventory, async sync from purchases |

Shared infrastructure: MariaDB (per-service schema), Redis (distributed stock and balance), RabbitMQ (inventory events).

## Component Diagram

```mermaid
flowchart TB
    Client --> AuthService
    Client --> FlashSaleService

    subgraph auth [Auth Service :8081]
        AuthService[JWT Issue]
    end

    subgraph flashsale [Flash Sale Service :8082]
        JwtFilter[JWT Filter]
        GuavaCache[Guava Config Cache]
        RedisLua[Redis Lua Reserve]
        OrderDB[(flash_sale_orders)]
        ConfigDB[(flash_sales)]
    end

    subgraph async [Inventory Sync]
        Queue[RedisList or RabbitMQ or Kafka]
        Consumer[Inventory Consumer]
        ProductDB[(products)]
    end

    FlashSaleService --> JwtFilter
    JwtFilter --> GuavaCache
    JwtFilter --> RedisLua
    RedisLua --> OrderDB
    FlashSaleService --> Queue
    Queue --> Consumer
    Consumer --> ProductDB
    GuavaCache -.-> ConfigDB
```

## Purchase Flow (Happy Path)

```mermaid
sequenceDiagram
    participant C as Client
    participant A as AuthService
    participant FS as FlashSaleService
    participant G as GuavaCache
    participant R as Redis
    participant DB as MariaDB
    participant Q as MessageQueue
    participant INV as InventoryService

    C->>A: POST /auth/login
    A-->>C: JWT accessToken

    C->>FS: POST /flashsale/purchase + Bearer JWT
    FS->>FS: Validate JWT, extract userId
    FS->>G: Get active slot config + salePrice
    FS->>R: Lua atomic reserve
    alt sold out daily limit or insufficient balance
        FS-->>C: 409 Conflict
    else success
        FS->>DB: INSERT order + purchase_outbox PENDING
        FS-->>C: 200 purchaseId
        FS->>Q: Outbox relay publishes order.created
        Q->>INV: Consume event
        INV->>DB: Decrement global_quantity + user_balances
        INV-->>FS: Ack or DLQ
        FS->>FS: Outbox COMPLETED or FAILED (compensate sold on FAILED)
    end
```

## Business Rule Mapping

| Requirement | Design Step |
|-------------|-------------|
| DB-managed flash sale config | [02-config-cache-guava.md](02-config-cache-guava.md) |
| Only authenticated users can purchase | [01-authenticated-purchase.md](01-authenticated-purchase.md) |
| No oversell under concurrency | [03-redis-distributed-stock.md](03-redis-distributed-stock.md) |
| One purchase per user per day | [03-redis-distributed-stock.md](03-redis-distributed-stock.md) |
| Balance deduction at purchase | [03-redis-distributed-stock.md](03-redis-distributed-stock.md) |
| Multi-instance horizontal scaling | 01, 02, 03 |
| 500 TPS target | 02 (Guava reads) + 03 (Redis atomic writes) + Resilience4j API throttle (`shared/rate-limit-spring`) |
| Inventory synchronization | [04-inventory-sync-options.md](04-inventory-sync-options.md), [05-inventory-consumer.md](05-inventory-consumer.md) |
| Idempotent inventory updates | [05-inventory-consumer.md](05-inventory-consumer.md) |

## Consistency Model

| Data | Consistency | Store |
|------|-------------|-------|
| Flash sale config | Eventually consistent (per-instance Guava, no stale) | DB + Guava |
| Flash sale stock | Strongly consistent at purchase time | Redis Lua |
| User balance (hot path) | Strongly consistent at purchase time | Redis Lua |
| Orders | Durable after Redis reserve | MariaDB |
| DB user_balances | Deferred reconciliation | MariaDB (later) |
| Global inventory | Eventually consistent | MariaDB (async consumer) |

## Chosen Defaults (editable)

| Decision | Choice | Alternative |
|----------|--------|-------------|
| Auth mechanism | JWT (stateless) | Session + Redis |
| Config cache | Guava per instance | Redis cache |
| Stock control | Redis Hash + Lua + HINCRBY | DB optimistic locking |
| Balance at purchase | Redis Hash + Lua + HINCRBY | DB transaction (deferred sync) |
| API rate limiting | Resilience4j per-IP (`shared/rate-limit-spring`) | Redis, API Gateway |
| Inventory sync transport | RabbitMQ | Redis List, Kafka |

See [04-inventory-sync-options.md](04-inventory-sync-options.md) for full comparison.
