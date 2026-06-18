# Step 4 — Inventory Sync Options

After a successful Redis reserve, Flash Sale Service persists the order and an outbox row in one DB transaction, then publishes `order.created` asynchronously so Inventory Service can decrement global stock and persist balance.

## Common Pattern (All Options)

```mermaid
flowchart LR
    FS[FlashSaleService] -->|Lua sold++ balance--| R[Redis]
    FS -->|same DB txn| Outbox[(purchase_outbox PENDING)]
    Relay[Outbox Publisher] -->|order.created| Transport[Transport Layer]
    Transport --> INV[Inventory Consumer]
    INV -->|success| Ack[Ack + status COMPLETED]
    INV -->|failure| DLQ[DLQ]
    Relay -->|FAILED| Compensate[HINCRBY sold -1]
    INV --> PDB[(products + user_balances)]
```

### Outbox row (transactional with order insert)

| Column | Type | Notes |
|--------|------|-------|
| purchase_id | UUID | Same as `flash_sale_orders.id` |
| item_id | UUID | Product purchased |
| status | ENUM | `PENDING` → `PUBLISHED` → `COMPLETED` or `FAILED` |
| event_type | VARCHAR | `order.created` |
| payload | JSON | Serialized event body |
| created_at | DATETIME | Insert time |
| published_at | DATETIME | Nullable; set when message sent |
| completed_at | DATETIME | Nullable; set on final outcome |

```sql
CREATE TABLE purchase_outbox (
    purchase_id   CHAR(36)     NOT NULL,
    item_id       CHAR(36)     NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    event_type    VARCHAR(50)  NOT NULL,
    payload       JSON         NOT NULL,
    created_at    DATETIME     NOT NULL,
    published_at  DATETIME     NULL,
    completed_at  DATETIME     NULL,
    PRIMARY KEY (purchase_id)
);
```

Status lifecycle:

| Status | Meaning |
|--------|---------|
| `PENDING` | Order reserved; event not yet published |
| `PUBLISHED` | Message delivered to broker |
| `COMPLETED` | Consumer acked after inventory + balance write |
| `FAILED` | Consumer exhausted retries / DLQ; sold count compensated |

### Event payload (`order.created`)

```json
{
  "eventId": "uuid",
  "purchaseId": "uuid",
  "itemId": "uuid",
  "userId": "uuid",
  "quantity": 1,
  "priceMinor": 9900,
  "occurredAt": "2026-06-17T10:00:00Z"
}
```

### Purchase path (synchronous)

| Step | Action |
|------|--------|
| 1 | Lua: `HINCRBY sold +1`, `HINCRBY balance -price`, set daily flag |
| 2 | DB txn: `INSERT flash_sale_orders` + `INSERT purchase_outbox` (`status=PENDING`) |
| 3 | Return `purchaseId` to client |

Money and slot sold count are deducted in Redis on the hot path. DB `user_balances` is updated eventually by the consumer.

### Why async outbox?

| Benefit | Explanation |
|---------|-------------|
| Fast purchase response | Client gets `purchaseId` without waiting for inventory DB write |
| At-least-once publish | Outbox relay retries until broker accepts the message |
| Decoupled services | Inventory Service scales independently |
| Resilience | Consumer retries transient failures; DLQ for poison messages |
| Observable state | `purchase_outbox.status` shows pending vs published vs completed |

Purchase correctness (no oversell, no double charge on hot path) is guaranteed by Redis Lua in step 03. Inventory and DB balance sync are eventually consistent.

---

## Option 4.1 — Redis List as Queue

### Pattern

```
LPUSH fs:inventory:events <json>
BRPOP fs:inventory:events 0
```

Reliable variant using pending list:

```
RPOPLPUSH fs:inventory:events fs:inventory:processing
-- on success: LREM fs:inventory:processing
-- on failure: move back or to dead list
```

Outbox relay still required: read `purchase_outbox WHERE status=PENDING`, LPUSH payload, mark `PUBLISHED`.

### Pros

| Pro | Detail |
|-----|--------|
| No extra broker | Redis already required for stock control |
| Very low latency | LPUSH/BRPOP are sub-millisecond |
| Simple deployment | One less container in Docker Compose |
| Sufficient for assignment scale | Handles 500 TPS with multiple consumers |

### Cons

| Con | Detail |
|-----|--------|
| Weak delivery guarantees | Message lost if consumer crashes after BRPOP without RPOPLPUSH |
| Manual retry/DLQ | Must build dead-letter list and retry logic yourself |
| Manual status callback | Publisher must poll consumer result or use a reply list |
| Limited observability | No built-in admin UI like RabbitMQ management |
| Memory pressure | Large backlog consumes Redis RAM |

---

## Option 4.2 — RabbitMQ (Recommended)

### Topology

| Component | Name | Notes |
|-----------|------|-------|
| Exchange | `flashsale.orders` | direct, durable |
| Routing key | `order.created` | one message per purchase |
| Queue | `inventory.updates` | durable, bound to exchange |
| DLQ | `inventory.updates.dlq` | after max retries |
| Reply (optional) | `inventory.updates.results` | consumer publishes COMPLETED/FAILED for relay |

```mermaid
flowchart LR
    FS[Flash Sale API] -->|Lua + outbox PENDING| DB[(MariaDB)]
    Relay[Outbox Publisher] -->|routing key order.created| EX[flashsale.orders]
    EX --> Q[inventory.updates]
    Q --> C[Inventory Consumer]
    C -->|basicAck| Q
    C -.->|basicNack after N retries| DLQ[inventory.updates.dlq]
    C -.->|result event| Relay
    Relay -->|COMPLETED or FAILED| DB
    Relay -.->|FAILED: HINCRBY sold -1| R[Redis]
```

### Outbox publisher responsibilities

| Step | Action |
|------|--------|
| 1 | Poll `purchase_outbox WHERE status=PENDING` (or use transactional polling with `FOR UPDATE SKIP LOCKED`) |
| 2 | Publish payload to `flashsale.orders` / `order.created` |
| 3 | Update outbox `status=PUBLISHED`, set `published_at` |
| 4 | On consumer success (ack path or result message): `status=COMPLETED`, `completed_at=NOW()` |
| 5 | On consumer failure / DLQ: `status=FAILED`, `completed_at=NOW()`, compensate `HINCRBY sold -1` on slot hash |

Compensation on `FAILED` releases the reserved slot unit back to Redis. Balance refund on failure is editable (see step 05).

### Pros

| Pro | Detail |
|-----|--------|
| Mature ack/nack model | Consumer acks only after DB success |
| Built-in retry and DLQ | Failed messages route to dead letter queue |
| Spring AMQP integration | `@RabbitListener`, declarative bindings |
| Clear service boundaries | Explicit async contract between services |
| Fits assignment scope | Already chosen in implementation guide |

### Cons

| Con | Detail |
|-----|--------|
| Extra infrastructure | RabbitMQ container to deploy and monitor |
| Lower peak throughput | vs Redis List or Kafka on same hardware |
| SPOF without clustering | Single broker node is a failure point |
| Two-phase status | PENDING → PUBLISHED → COMPLETED requires relay + consumer coordination |

---

## Option 4.3 — Kafka

### Pattern

```
Topic: flashsale.order.created (partitioned by itemId)
Consumer group: inventory-service
DLT: flashsale.order.created.dlt
```

Outbox relay produces to Kafka instead of RabbitMQ. Status update pattern is the same.

### Pros

| Pro | Detail |
|-----|--------|
| Highest throughput | Millions of events/sec at scale |
| Durable log with replay | Re-process historical events for recovery or audit |
| Consumer groups | Horizontal scale with partition assignment |
| Multiple downstream consumers | Analytics, notifications, inventory from same topic |

### Cons

| Con | Detail |
|-----|--------|
| Heavy operations | KRaft/ZooKeeper, partition tuning, retention policies |
| Overkill for assignment | Low-volume inventory sync does not need Kafka |
| Higher latency | Batch-oriented; slower than Redis List for single events |
| Steeper learning curve | Offset management, idempotent consumers required |

---

## Decision Matrix (Editable)

| Criterion | Redis List | RabbitMQ | Kafka |
|-----------|------------|----------|-------|
| Infra simplicity | Best | Medium | Worst |
| Delivery guarantees | Weak without RPOPLPUSH | Strong | Strong |
| 500 TPS purchase path | OK | OK | OK |
| Transactional outbox | Yes (DB) | Yes (DB) | Yes (DB) |
| Idempotent consumer required | Yes | Yes | Yes |
| Built-in DLQ / retry | Manual | Yes | DLT topic |
| Compensating sold on FAILED | Relay job | Relay job | Relay job |
| Fits current codebase | Possible | Chosen | Future migration |
| Ops overhead | Low | Medium | High |

## Recommendation

| Environment | Choice |
|-------------|--------|
| Assignment / interview | **RabbitMQ** — outbox relay, ack/nack, DLQ, matches implementation guide |
| Infra-minimal local dev | Redis List — acceptable with RPOPLPUSH + idempotent consumer |
| Production at scale | Kafka — if many consumers, replay, or very high event volume |

## Editable Decision

```
Chosen transport: RabbitMQ
Event name: order.created
Outbox table: purchase_outbox (purchase_id, item_id, status)
Compensate on FAILED: HINCRBY sold -1 (balance refund: editable in 05)
Fallback documented: Redis List
Future path: Kafka
```

## Related Steps

- Consumer implementation: [05-inventory-consumer.md](05-inventory-consumer.md)
- Redis reserve before outbox insert: [03-redis-distributed-stock.md](03-redis-distributed-stock.md)

## Prev / Next

- Prev: [03-redis-distributed-stock.md](03-redis-distributed-stock.md)
- Next: [05-inventory-consumer.md](05-inventory-consumer.md)
