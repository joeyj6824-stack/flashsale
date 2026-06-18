# Step 5 — Inventory Consumer

Inventory Service consumes `PurchaseEvent` messages and decrements `products.global_quantity` idempotently.

## Consumer Responsibilities

```mermaid
flowchart TD
    Receive[Receive PurchaseEvent] --> Parse[Deserialize JSON]
    Parse --> Idempotent{orderId already processed?}
    Idempotent -->|yes| AckSkip[Ack message, no-op]
    Idempotent -->|no| Decrement[Decrement global_quantity]
    Decrement -->|success| Record[Insert processed_events]
    Record --> Ack[Ack message]
    Decrement -->|failure| Retry[Retry or DLQ]
```

| Step | Action |
|------|--------|
| 1 | Deserialize `PurchaseEvent` |
| 2 | Check idempotency by `orderId` |
| 3 | Decrement `products.global_quantity` where `global_quantity >= quantity` |
| 4 | Record `orderId` in `processed_events` |
| 5 | Ack message (transport-specific) |

## Idempotency (FR 1.3)

Duplicate delivery must not double-decrement inventory.

### processed_events table

| Column | Type | Constraint |
|--------|------|------------|
| order_id | UUID/BIGINT | PRIMARY KEY |
| product_id | UUID/BIGINT | NOT NULL |
| quantity | INT | NOT NULL |
| processed_at | DATETIME | NOT NULL |

```sql
INSERT INTO processed_events (order_id, product_id, quantity, processed_at)
VALUES (?, ?, ?, NOW())
ON DUPLICATE KEY UPDATE order_id = order_id;
```

If insert is duplicate, skip decrement and ack the message.

## Inventory Update

```sql
UPDATE products
SET global_quantity = global_quantity - :quantity,
    updated_at = NOW()
WHERE id = :productId
  AND global_quantity >= :quantity;
```

If zero rows updated, log warning (flash sale already reserved stock; global inventory may be out of sync — reconciliation job can fix).

## Failure Handling by Transport

### Redis List

| Stage | Action |
|-------|--------|
| Receive | `RPOPLPUSH fs:inventory:events fs:inventory:processing` |
| Success | `LREM fs:inventory:processing` |
| Failure | Increment retry counter; requeue or move to `fs:inventory:dead` |
| Max retries | Manual inspection of dead list |

### RabbitMQ (chosen)

| Stage | Action |
|-------|--------|
| Success | `channel.basicAck(deliveryTag, false)` |
| Transient failure | `basicNack(requeue=true)` |
| Max retries exceeded | Route to `inventory.updates.dlq` |
| Poison message | DLQ for manual review |

```mermaid
sequenceDiagram
    participant FS as FlashSaleService
    participant Q as RabbitMQ
    participant INV as InventoryConsumer
    participant DB as MariaDB

    FS->>Q: Publish PurchaseEvent
    Q->>INV: Deliver message
    INV->>DB: Check processed_events by orderId
    alt already processed
        INV->>Q: basicAck
    else new event
        INV->>DB: UPDATE products SET global_quantity -= 1
        INV->>DB: INSERT processed_events
        INV->>Q: basicAck
    end
```

### Kafka

| Stage | Action |
|-------|--------|
| Process | Consumer in group `inventory-service` |
| Success | Commit offset after DB transaction |
| Failure | Retry with backoff; send to DLT topic after N attempts |
| Replay | Reset offset to reprocess (idempotency table prevents duplicates) |

## Consistency Model

| Layer | Consistency | When |
|-------|-------------|------|
| Flash sale stock (Redis) | Strong | At purchase time |
| Order record (MariaDB) | Strong | Immediately after Redis reserve |
| Global inventory (MariaDB) | Eventual | After consumer processes event |

Lag between purchase and inventory update is acceptable per FR 1.3 (async synchronization).

## Stuck PENDING Orders (editable)

If message publish fails after DB insert, or consumer is down for extended period:

| Reconciliation | Action |
|----------------|--------|
| Scheduled job | Find orders PENDING older than N minutes |
| Republish | Re-send PurchaseEvent for unprocessed orders |
| Alert | Notify ops if DLQ depth exceeds threshold |

### Editable parameters

```yaml
inventory:
  consumer:
    max-retries: 3
    dlq-name: inventory.updates.dlq
  reconciliation:
    pending-order-threshold-minutes: 15
    cron: "0 */5 * * * *"
```

## End-to-End Sequence

```mermaid
sequenceDiagram
    participant C as Client
    participant FS as FlashSaleService
    participant R as Redis
    participant ODB as flash_sale_orders
    participant Q as RabbitMQ
    participant INV as InventoryService
    participant PDB as products

    C->>FS: POST /flashsale/purchase
    FS->>R: Lua reserve (HINCRBY)
    FS->>ODB: INSERT PENDING
    FS->>Q: Publish PurchaseEvent
    FS-->>C: 200 orderId

    Q->>INV: Deliver event
    INV->>INV: Idempotency check
    INV->>PDB: global_quantity -= 1
    INV->>INV: Record processed_events
    INV->>Q: Ack
```

## Related Steps

- Transport comparison: [04-inventory-sync-options.md](04-inventory-sync-options.md)
- When event is produced: [03-redis-distributed-stock.md](03-redis-distributed-stock.md)

## Prev / Next

- Prev: [04-inventory-sync-options.md](04-inventory-sync-options.md)
- Overview: [00-overview.md](00-overview.md)
