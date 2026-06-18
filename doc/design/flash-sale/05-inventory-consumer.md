# Step 5 — Inventory Consumer

Inventory Service consumes `order.created` messages from RabbitMQ, decrements `products.global_quantity` and persists the balance deduction idempotently. Flash Sale outbox relay marks each purchase `COMPLETED` or `FAILED`; on `FAILED` it compensates Redis sold count.

## End-to-End Flow

```mermaid
sequenceDiagram
    participant C as Client
    participant FS as FlashSaleService
    participant R as Redis
    participant DB as MariaDB
    participant Relay as OutboxPublisher
    participant Q as RabbitMQ
    participant INV as InventoryConsumer

    C->>FS: POST /flashsale/purchase
    FS->>R: Lua HINCRBY sold +1, balance -price
    FS->>DB: INSERT order + purchase_outbox (PENDING)
    FS-->>C: 200 purchaseId

    Relay->>DB: SELECT outbox WHERE status=PENDING
    Relay->>Q: Publish order.created
    Relay->>DB: UPDATE outbox status=PUBLISHED

    Q->>INV: Deliver message
    alt inventory + balance OK
        INV->>INV: Idempotency check
        INV->>DB: global_quantity -= 1, user_balances -= price
        INV->>Q: basicAck
        Relay->>DB: UPDATE outbox status=COMPLETED
    else failure after max retries
        INV->>Q: basicNack → DLQ
        Relay->>DB: UPDATE outbox status=FAILED
        Relay->>R: HINCRBY sold -1 (compensate)
    end
```

## Consumer Responsibilities

```mermaid
flowchart TD
    Receive[Receive order.created] --> Parse[Deserialize JSON]
    Parse --> Idempotent{purchaseId already processed?}
    Idempotent -->|yes| AckSkip[Ack message, no-op]
    Idempotent -->|no| Decrement[Decrement global_quantity]
    Decrement --> Balance[Deduct user_balances in DB]
    Balance -->|both OK| Record[Insert processed_events]
    Record --> Ack[Ack message]
    Balance -->|either fails| Retry[Retry or DLQ]
    Decrement -->|zero rows| Retry
```

| Step | Action |
|------|--------|
| 1 | Deserialize `order.created` payload |
| 2 | Check idempotency by `purchaseId` |
| 3 | Decrement `products.global_quantity` where `global_quantity >= quantity` |
| 4 | Deduct `user_balances.balance` by `priceMinor` for `userId` |
| 5 | Record `purchaseId` in `processed_events` |
| 6 | Ack message only if steps 3–5 succeed in one DB transaction |

Both quantity and balance must succeed before ack. Partial success is rolled back by the DB transaction.

## Idempotency (FR 1.3)

Duplicate delivery must not double-decrement inventory or double-charge balance.

### processed_events table

| Column | Type | Constraint |
|--------|------|------------|
| purchase_id | UUID | PRIMARY KEY |
| item_id | UUID | NOT NULL |
| user_id | UUID | NOT NULL |
| quantity | INT | NOT NULL |
| price_minor | BIGINT | NOT NULL |
| processed_at | DATETIME | NOT NULL |

```sql
INSERT INTO processed_events (purchase_id, item_id, user_id, quantity, price_minor, processed_at)
VALUES (?, ?, ?, ?, ?, NOW())
ON DUPLICATE KEY UPDATE purchase_id = purchase_id;
```

If insert is duplicate, skip decrement and ack the message.

## Inventory and Balance Update

Single DB transaction per message:

```sql
UPDATE products
SET global_quantity = global_quantity - :quantity,
    updated_at = NOW()
WHERE id = :itemId
  AND global_quantity >= :quantity;

UPDATE user_balances
SET balance = balance - :priceMinor,
    updated_at = NOW()
WHERE user_id = :userId
  AND balance >= :priceMinor;
```

If either update affects zero rows, roll back and nack for retry.

Redis already deducted balance on the hot path; this write makes DB `user_balances` consistent with the purchase.

## Outbox Status Updates (Publisher / Relay)

The outbox relay (or a dedicated result listener) owns final status on `purchase_outbox`.

| Trigger | Outbox status | Side effect |
|---------|---------------|-------------|
| Message accepted by broker | `PUBLISHED` | Set `published_at` |
| Consumer ack (inventory + balance OK) | `COMPLETED` | Set `completed_at` |
| Message in DLQ / permanent failure | `FAILED` | Set `completed_at`, `HINCRBY sold -1` on `fs:slot:{slotId}:sold` |

### Compensation on FAILED

| Resource | Action |
|----------|--------|
| Redis sold | `HINCRBY fs:slot:{slotId}:sold {itemId} -1` |
| Redis balance | Editable: `HINCRBY fs:user:balance {userId} +price` (recommended for consistency) |
| Redis daily flag | Editable: `HDEL fs:user:{yyyyMMdd} {userId}` if purchase fully rolled back |
| DB order | `UPDATE flash_sale_orders SET status=FAILED` |

Slot id is carried in the event payload or resolved from active slot at compensation time.

## Failure Handling — RabbitMQ (chosen)

| Stage | Action |
|-------|--------|
| Success (quantity + balance) | `channel.basicAck(deliveryTag, false)` |
| Transient failure | `basicNack(requeue=true)` |
| Max retries exceeded | Route to `inventory.updates.dlq` |
| Poison message | DLQ for manual review; relay sets outbox `FAILED` and compensates sold |

```mermaid
sequenceDiagram
    participant Relay as OutboxPublisher
    participant Q as RabbitMQ
    participant INV as InventoryConsumer
    participant DB as MariaDB

    Relay->>Q: Publish order.created
    Q->>INV: Deliver message
    INV->>DB: Check processed_events by purchaseId
    alt already processed
        INV->>Q: basicAck
    else new event
        INV->>DB: BEGIN
        INV->>DB: UPDATE products global_quantity -= 1
        INV->>DB: UPDATE user_balances balance -= price
        INV->>DB: INSERT processed_events
        INV->>DB: COMMIT
        INV->>Q: basicAck
        Relay->>DB: outbox status=COMPLETED
    end
```

### DLQ path

```mermaid
sequenceDiagram
    participant INV as InventoryConsumer
    participant Q as RabbitMQ
    participant DLQ as inventory.updates.dlq
    participant Relay as OutboxPublisher
    participant R as Redis

    INV->>Q: basicNack requeue=false (max retries)
    Q->>DLQ: Dead letter
    Relay->>Relay: Detect DLQ or result=FAILED
    Relay->>DB: outbox status=FAILED
    Relay->>R: HINCRBY sold -1
```

## Failure Handling by Transport

### Redis List

| Stage | Action |
|-------|--------|
| Relay publish | `LPUSH fs:inventory:events` then mark `PUBLISHED` |
| Receive | `RPOPLPUSH fs:inventory:events fs:inventory:processing` |
| Success | `LREM fs:inventory:processing`, outbox `COMPLETED` |
| Failure | Requeue or move to `fs:inventory:dead`, outbox `FAILED`, compensate sold |

### Kafka

| Stage | Action |
|-------|--------|
| Relay publish | Produce to `flashsale.order.created` |
| Process | Consumer group `inventory-service` |
| Success | Commit offset; outbox `COMPLETED` |
| Failure | Retry with backoff; DLT topic; outbox `FAILED`, compensate sold |

## Consistency Model

| Layer | Consistency | When |
|-------|-------------|------|
| Flash sale stock (Redis sold) | Strong | At purchase time (Lua) |
| User balance (Redis) | Strong | At purchase time (Lua) |
| Order + outbox (MariaDB) | Strong | Same transaction after Redis reserve |
| Outbox publish | At-least-once | Relay retries until broker ack |
| Global inventory (MariaDB) | Eventual | After consumer processes event |
| DB user_balances | Eventual | After consumer processes event |

Lag between purchase and inventory/balance DB sync is acceptable per FR 1.3 (async synchronization).

## Stuck PENDING / PUBLISHED Orders (editable)

| State | Risk | Reconciliation |
|-------|------|----------------|
| `PENDING` | Relay down; never published | Scheduled job republishes from outbox |
| `PUBLISHED` | Consumer down; never completed | Job checks age; alert if exceeds threshold |
| `FAILED` | Compensated sold; needs ops review | Inspect DLQ, fix data, optionally replay |

### Editable parameters

```yaml
inventory:
  consumer:
    max-retries: 3
    dlq-name: inventory.updates.dlq
  outbox:
    poll-interval-ms: 1000
    batch-size: 50
  reconciliation:
    pending-threshold-minutes: 15
    published-threshold-minutes: 30
    cron: "0 */5 * * * *"
  compensation:
    refund-redis-balance-on-failed: true
    clear-daily-flag-on-failed: true
```

## Related Steps

- Transport comparison and outbox schema: [04-inventory-sync-options.md](04-inventory-sync-options.md)
- Redis reserve before outbox insert: [03-redis-distributed-stock.md](03-redis-distributed-stock.md)

## Prev / Next

- Prev: [04-inventory-sync-options.md](04-inventory-sync-options.md)
- Overview: [00-overview.md](00-overview.md)
