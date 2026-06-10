# Event System — Outbox + Debezium (CDC) + Spring Cloud Stream + Saga

This document explains, end to end, how events move through the system: how a service **publishes**
an event reliably, how **Debezium** turns a database change into a Kafka message, how services
**consume** events with Spring Cloud Stream, and how the **order saga** is choreographed with
**idempotency** and **outbox reconciliation**.

---

## 1. The big picture

```
        ┌──────────────────────────────────────────────────────────────────────┐
        │ order-service (own DB: order_db)                                       │
 HTTP   │                                                                        │
 POST ─▶│ Controller → Mediator → PlaceOrderCommandHandler                       │
/orders │     (one DB transaction)                                               │
        │       ├─ INSERT orders (status=PENDING)                                │
        │       └─ INSERT outbox_events (event_type=OrderCreated, status=PENDING)│
        └───────────────────────────────┬────────────────────────────────────────┘
                                         │  Postgres writes both rows to the WAL
                                         ▼
                         ┌───────────────────────────────┐
                         │ Debezium (Kafka Connect)       │  reads the WAL via a
                         │ PostgresConnector per database │  logical replication slot
                         │ + Outbox Event Router (SMT)    │  (NOT by polling the table)
                         └───────────────┬────────────────┘
                                         │ routes by event_type
                                         ▼
                         ┌───────────────────────────────┐
                         │ Kafka topic: "OrderCreated"    │
                         └───────────────┬────────────────┘
                                         │
            ┌────────────────────────────┼────────────────────────────┐
            ▼                            ▼                            ▼
   product-service              order-service               (other consumers…)
   (Spring Cloud Stream)        reconciler consumer
   reserve stock                marks its outbox row SENT
```

Each service owns its **own database** (`order_db`, `product_db`, `payment_db`) and its own
`outbox_events` table. Debezium runs one connector per database.

---

## 2. Why this design (the problem it solves)

The classic distributed problem: *"save to my database AND publish an event"* must be **atomic**.
If you write the DB row and then call Kafka in two separate steps, a crash between them either loses
the event (DB committed, Kafka not) or emits a phantom event (Kafka sent, DB rolled back).

The **Transactional Outbox** pattern fixes this: the event is written as a **row in the same database
transaction** as the business change. Now there is a single commit — both succeed or both fail. A
separate process later ships those rows to Kafka. We use **Debezium (CDC)** as that process.

---

## 3. Publish side — the transactional outbox

### 3.1 Writing the event (in `common`)
`OutboxEventPublisher.publish(aggregateType, aggregateId, eventType, payload)`:
- Generates a UUID `eventId`.
- Serializes the payload to JSON and **embeds `eventId`** into it (the idempotency key — see §7).
- Inserts a row into `outbox_events` via `JdbcOutboxStorePort` (plain `JdbcTemplate`).

Because `JdbcTemplate` joins the **ambient Spring transaction**, the insert commits together with the
business writes. In order/product this transaction is opened by the mediator's `TransactionBehavior`;
in payment it's a `@Transactional` service method.

### 3.2 The table (`common/db/common-outbox.sql`)
```
outbox_events(
  id UUID PK,            -- == eventId embedded in the payload
  aggregate_type,        -- "order" | "product" | "payment"
  aggregate_id,          -- e.g. the orderId (used as the Kafka message key)
  event_type,            -- "OrderCreated", "StockReserved", … (used to pick the topic)
  payload TEXT,          -- the JSON event (includes eventId)
  status,                -- PENDING | SENT  (see §8 — Debezium does NOT use this)
  error_message,
  retry_count,
  created_at,
  processed_at)          -- set when we confirm it was published (see §8)
```

---

## 4. Debezium — turning a DB change into a Kafka message

Debezium is a **Change Data Capture (CDC)** tool. It does **not** poll the table. It reads Postgres's
**Write-Ahead Log (WAL)** — the transaction log every commit is written to — over a **logical
replication slot**.

### 4.1 Requirements (already set up)
- Postgres runs with `wal_level=logical` (set in `docker/docker-compose.yaml`).
- One database per service (`docker/postgres/init/01-create-databases.sql`).
- Kafka Connect with the Debezium plugin (`connect` service in compose).
- Connectors registered with `docker/debezium/register-connectors.sh`.

### 4.2 What a connector does (`docker/debezium/order-outbox-connector.json`)
- Connects to one database (`order_db`), captures only `public.outbox_events`.
- `plugin.name=pgoutput` (Postgres's built-in logical decoding — no extra plugin needed).
- Creates a **replication slot** (`order_outbox_slot`) and a **publication** (`order_outbox_pub`).
- On the WAL, it sees each `INSERT` into `outbox_events` and emits it downstream.

### 4.3 The Outbox Event Router (SMT)
A raw CDC message is a verbose envelope (`before`/`after`/`op`/`source`…). The **Outbox Event Router**
Single Message Transform turns it into a clean business event:

```
transforms.outbox.type                       = io.debezium.transforms.outbox.EventRouter
transforms.outbox.table.field.event.id       = id          -> message id
transforms.outbox.table.field.event.key       = aggregate_id -> Kafka message KEY
transforms.outbox.table.field.event.type      = event_type   -> used for routing
transforms.outbox.table.field.event.payload   = payload      -> Kafka message VALUE
transforms.outbox.route.by.field              = event_type
transforms.outbox.route.topic.replacement     = ${routedByValue}   -> topic name == event_type
```

With `value.converter = StringConverter`, the Kafka message **value is exactly our JSON payload
string** (the one containing `eventId`). The **topic name equals the `event_type`**, so:

| Producer service | event_type → topic                |
|------------------|-----------------------------------|
| order-service    | `OrderCreated`                    |
| product-service  | `StockReserved`, `StockRejected`  |
| payment-service  | `PaymentCompleted`, `PaymentFailed` |

### 4.4 How Debezium tracks "what have I published"
Crucially, Debezium's bookmark is **NOT a column in the table**. It is:
- the replication slot's `confirmed_flush_lsn` (its position in the WAL), and
- Kafka Connect's offset store (the `connect_offsets` topic).

So after publishing, the outbox **row is never updated by Debezium** — `status` stays `PENDING`
forever as far as Debezium is concerned. That is expected (see §8). If Kafka is briefly down,
Debezium retries internally and resumes from the slot; nothing is lost.

---

## 5. Consume side — Spring Cloud Stream (binder-agnostic)

Consumers use **Spring Cloud Stream** rather than raw `@KafkaListener`, so the messaging provider is a
**configuration choice**, not baked into code. A consumer is just a `Consumer<String>` bean bound to a
**destination** (topic) by configuration.

### 5.1 A consumer (order-service `OrderMessagingConfig`)
```java
@Bean public Consumer<String> stockReserved()  { return p -> apply(p, STOCK_RESERVED); }
@Bean public Consumer<String> paymentCompleted(){ return p -> apply(p, PAYMENT_COMPLETED); }
// apply(): parse JSON → mediator.send(new ApplyOrderEventCommand(orderId, transition, reason, eventId))
```

### 5.2 Binding it (config served by config-server, e.g. `configs/order-service/application.yaml`)
```yaml
spring:
  cloud:
    function:
      definition: stockReserved;stockRejected;paymentCompleted;paymentFailed;orderPublished
    stream:
      bindings:
        stockReserved-in-0:   { destination: StockReserved,  group: order-service }
        paymentCompleted-in-0:{ destination: PaymentCompleted, group: order-service }
        orderPublished-in-0:  { destination: OrderCreated,    group: order-outbox-reconciler }
```
- `<beanName>-in-0` is the input binding for that consumer.
- `destination` = Kafka topic; `group` = Kafka consumer group (durable, load-balanced across instances).
- Shared binder settings live in `configs/application.yaml` (`spring.cloud.stream.kafka.binder…`,
  `use-native-decoding: true` + `StringDeserializer` so the bean receives the raw JSON string).

### 5.3 Publishing is NOT done with Spring Cloud Stream here
We deliberately do **not** use SCSt producers. Publishing is the outbox + Debezium path (so it's
transactional). SCSt is used **only for consuming** — which is exactly where provider-portability
matters for us.

---

## 6. The order saga (sequential choreography)

No central orchestrator — each service reacts to events and emits the next one (via its own outbox).

```
order: PlaceOrder ──▶ OrderCreated
                          │
product: reserve stock ───┤
        success ─▶ StockReserved ──────────▶ payment: charge (~75%)
        fail    ─▶ StockRejected                 success ─▶ PaymentCompleted
                          │                       fail    ─▶ PaymentFailed
                          ▼
order consumes:  StockReserved   -> status STOCK_RESERVED
                 StockRejected   -> status CANCELLED (out of stock)
                 PaymentCompleted -> status CONFIRMED
                 PaymentFailed    -> status CANCELLED (payment declined)

product consumes (compensation):
                 PaymentCompleted -> finalize reservation (consume stock)
                 PaymentFailed    -> release reservation  (return stock)
```

State machine for an order: `PENDING → STOCK_RESERVED → CONFIRMED`, or `… → CANCELLED` at any failing
step. The only compensation is product-service releasing reserved stock when payment fails.

---

## 7. Idempotency — the inbox

Messaging is **at-least-once**: a consumer can see the same event twice (rebalance, retry, replay).
Processing a `StockReserved` twice must not charge twice. The **inbox** prevents that.

- Every event payload carries a stable **`eventId`** (the outbox row id, embedded by `OutboxEventPublisher`).
- `inbox_messages(message_id PK, …)` records processed ids; the insert is `ON CONFLICT DO NOTHING`,
  so a duplicate affects 0 rows and is reported as "already processed".
- **order/product** (mediator): saga commands implement `IdempotentRequest`; `InboxBehavior` runs the
  inbox insert **inside the same transaction** as the handler — so the dedup record and the business
  change commit together. If the id was seen before, the handler is skipped.
- **payment** (n-layered): calls `inboxService.markProcessed(eventId, …)` directly at the top of its
  `@Transactional` method.

Because the inbox insert shares the handler's transaction, a failure rolls back both, so the event is
safely reprocessed on redelivery.

---

## 8. Outbox reconciliation (status = SENT / processed_at)

Since Debezium never touches the row (§4.4), `status`/`processed_at` would stay PENDING forever. To
make those columns meaningful we **observe** publication and update the row ourselves:

- **Reconciler consumer** (per service, e.g. `OrderMessagingConfig.orderPublished`): subscribes to the
  service's **own** topics under a **separate group** (`<service>-outbox-reconciler`), reads `eventId`,
  and calls `OutboxReconciler.markPublished` → `UPDATE outbox_events SET status='SENT', processed_at=now
  WHERE id=eventId`. This is the proof "the event reached Kafka".
- **Stuck sweeper** (`OutboxStuckSweeper`, `@Scheduled`): periodically flags rows still `PENDING` beyond
  a threshold — `retry_count++`, `error_message='not confirmed published within Ns'`. This is your
  visibility into a publishing problem.

> Important nuance: with Debezium, **the application never does the publishing** — Debezium does, and it
> retries Kafka failures internally. So the app can only observe **successes** (by consuming the topic).
> A genuine publish failure never reaches a topic, so it is invisible to a consumer. The practical
> signal of a problem is therefore "a row stayed PENDING too long" (the sweeper), not an app-side
> publish-retry counter.

Tunables: `turkcell.outbox.reconciler.sweep-interval-ms` (default 60000),
`turkcell.outbox.reconciler.stale-threshold-ms` (default 30000).

---

## 9. End-to-end trace of one happy order

1. `POST /api/orders` → `PlaceOrderCommandHandler` in one tx: `orders`(PENDING) + `outbox_events`(OrderCreated, PENDING).
2. Debezium reads the WAL insert → routes to topic **OrderCreated** (value = JSON incl. `eventId`).
3. order-service reconciler consumer marks the OrderCreated outbox row **SENT**.
4. product-service consumes OrderCreated → reserves stock → outbox **StockReserved** → Debezium → topic.
5. payment-service consumes StockReserved (inbox-deduped) → charges (~75%) → outbox **PaymentCompleted** → topic.
6. order-service consumes StockReserved → status **STOCK_RESERVED**; then PaymentCompleted → **CONFIRMED**.
7. product-service consumes PaymentCompleted → finalizes the reservation.

Throughout, every state change + emitted event is one atomic DB transaction; every consumer is
idempotent; every published row is reconciled to SENT.

---

## 10. Swapping the messaging provider (e.g. RabbitMQ / NATS)

Because consumers are plain `Consumer<String>` beans:
1. Replace the binder dependency, e.g. `spring-cloud-starter-stream-kafka` →
   `spring-cloud-starter-stream-rabbit`.
2. Replace the binder block in `configs/application.yaml` (`spring.cloud.stream.kafka…` →
   `spring.cloud.stream.rabbit…`). The `bindings` (destination + group) stay the same.
3. The consumer **code does not change.**

Caveat: the **publish** side is tied to Debezium + Postgres logical decoding. Moving off Postgres, or to
a broker Debezium can't sink to, means revisiting the outbox shipping mechanism (e.g. Debezium's broker
sink, or a polling publisher). The consume side stays portable.

---

## 11. Operations cheat-sheet

- **Start infra:** `docker compose -f docker/docker-compose.yaml up -d`
- **Register connectors:** `docker/debezium/register-connectors.sh`
- **Connector status:** `curl localhost:8083/connectors?expand=status`
- **Replication slots:** `SELECT slot_name, active, confirmed_flush_lsn FROM pg_replication_slots;`
- **Topics:** `kafka-topics.sh --bootstrap-server localhost:9092 --list`
- **Outbox health:** `SELECT status, count(*) FROM outbox_events GROUP BY status;`
- **Retention (recommended next step):** periodically delete old `status='SENT'` outbox rows and old
  `inbox_messages`; both grow unbounded otherwise.
