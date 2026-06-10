# Postman — Turkcell Microservices

Import both files into Postman:

- `turkcell-microservices.postman_collection.json` — the requests
- `turkcell-local.postman_environment.json` — the `Turkcell Local` environment

All application requests go through the **API Gateway** (`http://localhost:8090`), which routes:

| Path              | Service          |
|-------------------|------------------|
| `/api/orders/**`   | order-service    |
| `/api/products/**` | product-service  |
| `/api/payments/**` | payment-service  |

## Order saga walkthrough

1. **Products → List products** — pick a seeded product id.
2. **Orders → Create order (happy path)** — order is `PENDING`; `OrderCreated` is written to the
   order outbox. The created id is stored in the `orderId` variable.
3. Debezium streams the outbox row to Kafka:
   `OrderCreated` → product reserves stock → `StockReserved` → payment charges (~75%) →
   `PaymentCompleted` / `PaymentFailed`.
4. **Orders → Get order by id** — status resolves to `CONFIRMED` (success) or `CANCELLED`
   (stock or payment failure). On payment failure, product-service releases the reserved stock.
5. **Orders → Create order (out of stock)** — uses Cookbook (0 stock) to show the
   `StockRejected → CANCELLED` path.

The **Infrastructure** folder has Eureka registry, Config Server, and Debezium connector status.
