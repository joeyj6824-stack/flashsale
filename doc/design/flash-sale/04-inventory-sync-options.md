# Step 4 — Inventory Sync Options

After a successful purchase, Flash Sale Service publishes a `PurchaseEvent` so Inventory Service can decrement global product stock asynchronously.

## Common Pattern (All Options)

```mermaid
flowchart LR
    FS[FlashSaleService] -->|after Redis reserve + DB order| Publish[Publish PurchaseEvent]
    Publish --> Transport[Transport Layer]
    Transport --> INV[Inventory Consumer]
    INV --> DB[(products.global_quantity)]
```

### Event payload

```json
{
  "eventId": "uuid",
  "orderId": "uuid",
  "productId": "uuid",
  "quantity": 1,
  "occurredAt": "2026-06-17T10:00:00Z"
}
```

### Why async?

| Benefit | Explanation |
|---------|-------------|
| Fast purchase response | Client gets orderId without waiting for inventory DB write |
| Decoupled services | Inventory Service scales independently |
| Resilience | Retry on transient inventory failures without blocking purchase |

Purchase correctness (no oversell) is already guaranteed by Redis in step 03. Inventory sync is eventually consistent.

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
| Limited observability | No built-in admin UI like RabbitMQ management |
| Memory pressure | Large backlog consumes Redis RAM |
| Competing consumers | BRPOP works but no partition-level ordering |

---

## Option 4.2 — RabbitMQ (Recommended)

### Topology

| Component | Name | Notes |
|-----------|------|-------|
| Exchange | `flashsale.orders` | direct, durable |
| Routing key | `purchase.created` | one message per purchase |
| Queue | `inventory.updates` | durable, bound to exchange |
| DLQ | `inventory.updates.dlq` | after max retries |

```mermaid
flowchart LR
    FS[FlashSale Publisher] -->|routing key purchase.created| EX[flashsale.orders]
    EX --> Q[inventory.updates]
    Q --> C[Inventory Consumer]
    Q -.->|nack after N retries| DLQ[inventory.updates.dlq]
```

### Pros

| Pro | Detail |
|-----|--------|
| Mature ack/nack model | Consumer acks only after DB success |
| Built-in retry and DLQ | Failed messages route to dead letter queue |
| Spring AMQP integration | @RabbitListener, declarative bindings |
| Clear service boundaries | Explicit async contract between services |
| Fits assignment scope | Already chosen in implementation guide |

### Cons

| Con | Detail |
|-----|--------|
| Extra infrastructure | RabbitMQ container to deploy and monitor |
| Lower peak throughput | vs Redis List or Kafka on same hardware |
| SPOF without clustering | Single broker node is a failure point |
| No global ordering | Ordering not guaranteed across consumers |

---

## Option 4.3 — Kafka

### Pattern

```
Topic: flashsale.purchase.events (partitioned by productId)
Consumer group: inventory-service
```

### Pros

| Pro | Detail |
|-----|--------|
| Highest throughput | Millions of events/sec at scale |
| Durable log with replay | Re-process historical events for recovery or audit |
| Consumer groups | Horizontal scale with partition assignment |
| Multiple downstream consumers | Analytics, notifications, inventory from same topic |
| Event sourcing friendly | Natural fit for audit trail |

### Cons

| Con | Detail |
|-----|--------|
| Heavy operations | KRaft/ZooKeeper, partition tuning, retention policies |
| Overkill for assignment | Low-volume inventory sync does not need Kafka |
| Higher latency | Batch-oriented; slower than Redis List for single events |
| Ordering per partition only | Cross-product ordering not guaranteed |
| Steeper learning curve | Offset management, idempotent consumers required |

---

## Decision Matrix (Editable)

| Criterion | Redis List | RabbitMQ | Kafka |
|-----------|------------|----------|-------|
| Infra simplicity | Best | Medium | Worst |
| Delivery guarantees | Weak without RPOPLPUSH | Strong | Strong |
| 500 TPS purchase path | OK | OK | OK |
| Idempotent consumer required | Yes | Yes | Yes |
| Built-in DLQ / retry | Manual | Yes | DLT topic |
| Replay capability | Limited | Limited | Excellent |
| Fits current codebase | Possible | Chosen | Future migration |
| Ops overhead | Low | Medium | High |

## Recommendation

| Environment | Choice |
|-------------|--------|
| Assignment / interview | **RabbitMQ** — clear async boundary, ack/nack, matches implementation guide |
| Infra-minimal local dev | Redis List — acceptable with RPOPLPUSH + idempotent consumer |
| Production at scale | Kafka — if many consumers, replay, or very high event volume |

## Editable Decision

```
Chosen transport: RabbitMQ
Fallback documented: Redis List
Future path: Kafka
```

## Related Steps

- Consumer implementation: [05-inventory-consumer.md](05-inventory-consumer.md)
- When event is published: [03-redis-distributed-stock.md](03-redis-distributed-stock.md)

## Prev / Next

- Prev: [03-redis-distributed-stock.md](03-redis-distributed-stock.md)
- Next: [05-inventory-consumer.md](05-inventory-consumer.md)
