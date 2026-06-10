<h1 align="center">
  <img src="https://readme-typing-svg.demolab.com?font=JetBrains+Mono&weight=600&size=28&duration=3000&pause=1000&color=B8D8B0&center=true&vCenter=true&random=false&width=500&lines=%C3%96mer+Ekmen;Software+Engineer;Mathematics+Graduate" alt="Typing SVG" />
</h1>

<p align="center">
  <a href="https://www.omerekmen.com"><img src="https://img.shields.io/badge/Portfolio-omerekmen.com-B8D8B0?style=for-the-badge&logo=safari&logoColor=white" alt="Portfolio" /></a>
  <a href="https://linkedin.com/in/omerekmenn"><img src="https://img.shields.io/badge/LinkedIn-omerekmenn-0A66C2?style=for-the-badge&logo=linkedin&logoColor=white" alt="LinkedIn" /></a>
  <a href="mailto:omerekmenn@gmail.com"><img src="https://img.shields.io/badge/Email-omerekmenn-EA4335?style=for-the-badge&logo=gmail&logoColor=white" alt="Email" /></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-21-007396?style=flat-square&logo=openjdk&logoColor=white" />
  <img src="https://img.shields.io/badge/Spring%20Boot-4.0.6-6DB33F?style=flat-square&logo=springboot&logoColor=white" />
  <img src="https://img.shields.io/badge/Spring%20Cloud-2025.1.1-6DB33F?style=flat-square&logo=spring&logoColor=white" />
  <img src="https://img.shields.io/badge/PostgreSQL-17-4169E1?style=flat-square&logo=postgresql&logoColor=white" />
  <img src="https://img.shields.io/badge/Apache%20Kafka-4.2-231F20?style=flat-square&logo=apachekafka&logoColor=white" />
  <img src="https://img.shields.io/badge/Debezium-CDC-FF6826?style=flat-square&logo=redhat&logoColor=white" />
</p>

---

# Turkcell GYGY 5.0 — Spring Microservices

An event-driven microservices system built during the **Turkcell GYGY 5.0 Java** training program.
It demonstrates a production-flavoured **order saga** across independent services using the
**Transactional Outbox** pattern, **Debezium** Change Data Capture, **Kafka** + **Spring Cloud
Stream**, **CQRS + Mediator**, **inbox idempotency**, and centralized configuration / service
discovery / API gateway from the Spring Cloud ecosystem.

> 📖 The event flow (outbox → Debezium → Kafka → consumers → saga) is documented in depth in
> **[EVENT_SYSTEM.md](EVENT_SYSTEM.md)**.

---

## ✨ Highlights

- **Transactional Outbox + Debezium CDC** — events are written to an `outbox_events` table in the
  *same DB transaction* as the business change; Debezium reads the Postgres WAL and publishes to Kafka.
- **Sequential saga (choreography)** — `OrderCreated → reserve stock → charge payment → confirm/cancel`,
  with stock-release **compensation** on payment failure.
- **CQRS + Mediator** — order/product use `Command`/`Query` + handlers behind a pipeline
  (Performance → Logging → Authorization → Validation → Transaction → Inbox).
- **Inbox idempotency** — every event carries a stable `eventId`; duplicates are processed at most once.
- **Outbox reconciler** — marks outbox rows `SENT`/`processed_at` once published, with a scheduled
  stale-sweeper for visibility into publishing problems.
- **Database-backed logging** — detailed `request_logs` / `exception_logs` per service.
- **Spring Cloud** — Config Server (git + native fallback), Eureka discovery, API Gateway with
  client-side load balancing, environment profiles (`dev`).
- **`common` library** — shared infrastructure delivered via Spring Boot **auto-configuration**
  (opt-in modules for security, persistence, outbox, inbox).
- **One-command developer experience** — a root [`Makefile`](Makefile) for everything.

---

## 🏗️ Architecture

```
                                  ┌─────────────────┐
   client ──HTTP──▶  API Gateway  │  gateway-server │  :8090   (lb:// via Eureka)
                                  └────────┬────────┘
                 ┌─────────────────────────┼─────────────────────────┐
                 ▼                         ▼                          ▼
          ┌─────────────┐          ┌─────────────┐           ┌─────────────┐
          │order-service│          │product-svc  │           │payment-svc  │
          │   :8085     │          │   :8082     │           │   :8084     │
          │  order_db   │          │ product_db  │           │ payment_db  │
          └──────┬──────┘          └──────┬──────┘           └──────┬──────┘
                 │ outbox_events           │ outbox_events           │ outbox_events
                 └───────────┬─────────────┴────────────┬────────────┘
                             ▼ (WAL / logical replication)
                   ┌───────────────────────┐
                   │ Debezium (Kafka Connect)│  :8083
                   │  Outbox Event Router    │
                   └───────────┬─────────────┘
                               ▼
                   ┌───────────────────────┐        ┌──────────────┐   ┌─────────────────┐
                   │   Apache Kafka :9092   │        │ Eureka :8761 │   │ Config Sv :8888 │
                   │ topics = event types   │        │  discovery   │   │  git + native   │
                   └───────────────────────┘        └──────────────┘   └─────────────────┘
```

Each service **owns its own database**; there is one Debezium connector per database. Publishing is
done via the outbox (not Spring Cloud Stream); consuming is done via Spring Cloud Stream functional
consumers (so the broker is swappable).

---

## 🧰 Tech Stack

| Area | Technology |
|------|------------|
| Language / Build | Java 21, Maven (multi-module reactor) |
| Framework | Spring Boot 4.0.6, Spring Cloud 2025.1.1 |
| Discovery / Gateway / Config | Netflix Eureka, Spring Cloud Gateway (MVC), Spring Cloud Config |
| Messaging | Apache Kafka 4.2, Spring Cloud Stream (Kafka binder) |
| CDC | Debezium 2.7 (PostgreSQL connector, Outbox Event Router SMT) |
| Database | PostgreSQL 17 (database-per-service) |
| Patterns | Transactional Outbox, Saga (choreography), Inbox, CQRS + Mediator |

---

## 📁 Workspace Layout

```text
spring-microservices/
├─ Makefile                      # one-command dev workflow (see below)
├─ EVENT_SYSTEM.md               # deep-dive on outbox + Debezium + saga
├─ README.md
├─ docker/
│  ├─ docker-compose.yaml        # postgres (wal_level=logical), kafka, kafka-ui, connect
│  ├─ postgres/init/             # creates order_db / product_db / payment_db
│  └─ debezium/                  # connector configs + register-connectors.sh
├─ postman/                      # collection + environment + walkthrough
└─ microservices/                # Maven reactor (root pom.xml)
   ├─ common/                    # shared library (auto-configured)
   ├─ config-server/             # Spring Cloud Config Server          :8888
   ├─ eureka-server/             # service discovery                   :8761
   ├─ gateway-server/            # API gateway                         :8090
   ├─ order-service/             # CQRS + saga                         :8085
   ├─ product-service/           # CQRS + saga                         :8082
   ├─ payment-service/           # n-layered + saga                    :8084
   ├─ user-service/              # skeleton (auth deferred)
   └─ configs/                   # externalized config served by config-server
      ├─ application.yaml        # shared
      ├─ application-dev.yaml    # dev profile overrides
      └─ <service>/application.yaml
```

---

## 🧩 Services & Ports

| Service | Port | Role |
|---------|------|------|
| config-server | 8888 | Serves config (git backend + `native` filesystem fallback) |
| eureka-server | 8761 | Service registry |
| gateway-server | 8090 | API gateway (`/api/**` → services via `lb://`) |
| order-service | 8085 | Places orders, drives the saga (CQRS) |
| product-service | 8082 | Stock reserve / confirm / release (CQRS) |
| payment-service | 8084 | Payment processing (~75% success), n-layered |
| Kafka Connect (Debezium) | 8083 | CDC connectors |
| Kafka | 9092 | Broker |
| Kafka UI | 8080 | Topic browser |
| PostgreSQL | 5432 | Databases: `order_db`, `product_db`, `payment_db` |

> order-service uses **8085** because **8083** is Kafka Connect's port. The gateway reaches it via
> Eureka, so the exact port is internal.

---

## 🔌 The `common` library

Shared infrastructure, wired into any service by **just depending on it** (Spring Boot
auto-configuration — no `@ComponentScan` needed):

| Module | Always on? | Enable with |
|--------|-----------|-------------|
| Mediator + CQRS pipeline (Performance, Logging, Authorization, Validation, Transaction) | ✅ | — |
| Exception handling (`GlobalExceptionHandler`, `ApiResult`) | ✅ | — |
| DB log persistence (`request_logs`, `exception_logs`) | ✅ (when a DataSource exists) | `turkcell.logging.persistence.enabled` |
| HTTP request logging filter (n-layered services) | opt-in | `turkcell.logging.http.enabled=true` |
| Transactional outbox + reconciler | opt-in | `turkcell.outbox.enabled=true` |
| Inbox idempotency | opt-in | `turkcell.inbox.enabled=true` |
| JWT security | opt-in | `turkcell.security.jwt.enabled=true` |

---

## ✅ Prerequisites

- **JDK 21**
- **Maven** (the system `mvn`; the reactor root is `microservices/pom.xml`)
- **Docker** + Docker Compose
- **Python 3** (used by `make status` and the connector registration script)

---

## 🚀 Quick Start (with `make`)

From the project root:

```bash
make build      # build all modules (skip tests)
make up         # start postgres + kafka + kafka-ui + connect (Docker)
make start      # start config-server, eureka, gateway and all services (background; logs in ./logs)
make connectors # register the Debezium outbox connectors (once services created their tables)
make status     # show what's registered in Eureka
```

Then place an order through the gateway (see [API usage](#-api-usage)). Stop everything with:

```bash
make stop       # stop the JVM apps
make down       # stop Docker infra      (make reset = down + wipe volumes)
```

Or do the whole thing in one shot:

```bash
make all        # build + up + start + (wait) + connectors
```

> Run `make help` to see every target.

---

## 🛠️ Makefile Command Reference

| Command | What it does | Direct equivalent |
|---------|--------------|-------------------|
| `make build` | Build all modules, skip tests | `mvn -f microservices/pom.xml -DskipTests install` |
| `make clean` | Maven clean | `mvn -f microservices/pom.xml clean` |
| `make up` | Start Docker infra (detached) | `docker compose -f docker/docker-compose.yaml up -d` |
| `make down` | Stop Docker infra | `docker compose -f docker/docker-compose.yaml down` |
| `make reset` | Stop infra **and wipe volumes** | `docker compose -f docker/docker-compose.yaml down -v` |
| `make connectors` | Register Debezium connectors | `docker/debezium/register-connectors.sh` |
| `make ps` | Docker compose status | `docker compose -f docker/docker-compose.yaml ps` |
| `make config-server` | Run config-server (foreground) | `SPRING_PROFILES_ACTIVE=native mvn -f microservices/pom.xml -pl config-server spring-boot:run` |
| `make eureka` | Run eureka-server (foreground) | `mvn -f microservices/pom.xml -pl eureka-server spring-boot:run` |
| `make gateway` | Run gateway-server (foreground) | `mvn -f microservices/pom.xml -pl gateway-server spring-boot:run` |
| `make order` | Run order-service (foreground) | `mvn -f microservices/pom.xml -pl order-service spring-boot:run` |
| `make product` | Run product-service (foreground) | `mvn -f microservices/pom.xml -pl product-service spring-boot:run` |
| `make payment` | Run payment-service (foreground) | `mvn -f microservices/pom.xml -pl payment-service spring-boot:run` |
| `make start` | Start everything in the background | (the above, backgrounded into `./logs`) |
| `make scale` | Start **3 copies** each of order/product/payment | adds `SERVER_PORT=0` per instance |
| `make stop` | Stop all background apps | `pkill -f spring-boot:run` |
| `make restart` | `stop` then `start` | — |
| `make logs` | Tail all app logs | `tail -f logs/*.log` |
| `make status` | Show the Eureka registry | `curl localhost:8761/eureka/apps` |
| `make all` | build + up + start + connectors | — |

---

## 🧑‍💻 Running Without `make`

The startup **order matters**: Config Server first (services pull their config from it), then Eureka,
then the services, then the Gateway. Run Config Server with the `native` profile so it serves config
straight from the working tree (no git push needed):

```bash
# 1) infra
docker compose -f docker/docker-compose.yaml up -d

# 2) config-server (native filesystem backend)
SPRING_PROFILES_ACTIVE=native mvn -f microservices/pom.xml -pl config-server spring-boot:run

# 3) eureka, then the services, then the gateway (each in its own terminal)
mvn -f microservices/pom.xml -pl eureka-server  spring-boot:run
mvn -f microservices/pom.xml -pl order-service  spring-boot:run
mvn -f microservices/pom.xml -pl product-service spring-boot:run
mvn -f microservices/pom.xml -pl payment-service spring-boot:run
mvn -f microservices/pom.xml -pl gateway-server spring-boot:run

# 4) register Debezium connectors (after the services created their outbox tables)
docker/debezium/register-connectors.sh
```

---

## ⚖️ Scaling & Load Balancing

Eureka + Spring Cloud LoadBalancer let the gateway round-robin across multiple instances of a service.
To start **3 copies** of each business service (random ports, all registered under one name):

```bash
make scale                 # 3 instances each of order/product/payment
make scale INSTANCES=5     # or any count
make status                # see the instances per service in Eureka
```

Each instance is launched with `SERVER_PORT=0` (random port) and a unique
`eureka.instance.instance-id`, so they all register distinctly and share the Kafka consumer-group
work across partitions.

---

## 📡 API Usage

All application calls go through the gateway at `http://localhost:8090`:

| Path | Service |
|------|---------|
| `POST /api/orders`, `GET /api/orders/{id}`, `GET /api/orders` | order-service |
| `GET /api/products`, `GET /api/products/{id}` | product-service |
| `POST /api/payments` | payment-service (standalone simulation) |

**Place an order (happy path):**

```bash
curl -X POST http://localhost:8090/api/orders \
  -H "Content-Type: application/json" \
  -d '{
        "customerId": "customer-1",
        "items": [
          {"productId":"a0000000-0000-0000-0000-000000000001","productName":"Laptop","quantity":1,"unitPrice":1500.00},
          {"productId":"a0000000-0000-0000-0000-000000000002","productName":"Phone","quantity":2,"unitPrice":800.00}
        ]
      }'
```

Then poll `GET /api/orders/{id}` and watch the status move
`PENDING → STOCK_RESERVED → CONFIRMED` (or `CANCELLED` if stock/payment fails). Ordering the
seeded **Cookbook** (`a0000000-…-000000000005`, 0 stock) exercises the `StockRejected → CANCELLED`
path.

> A ready-to-import **Postman** collection + environment + walkthrough lives in
> [`postman/`](postman/).

---

## ⚙️ Configuration

- **Config Server** serves `microservices/configs/` to every service.
  - **Default (git backend):** the project's own repository; requires the config files to be pushed.
  - **`native` profile (recommended for local dev):** serves config straight from the working tree —
    `make start`/`make config-server` already use it.
- **Profiles:** services default to `dev` (`application-dev.yaml` adds SQL logging + debug). Add
  `application-prod.yaml` and run with `SPRING_PROFILES_ACTIVE=prod` for production differences.
- **Per-service config** (`configs/<service>/application.yaml`) sets the datasource (its own DB),
  Spring Cloud Stream bindings, and the opt-in module toggles.

---

## 🧪 Mock Data

`product-service` seeds a small catalog on startup (`db/product-data.sql`, idempotent via
`ON CONFLICT`): categories *Electronics* / *Books* and products *Laptop, Phone, Headphones, Novel,
Cookbook* (Cookbook intentionally has 0 stock).

---

## 🗒️ Recent Updates (June 9, 2026)

- **Spring Cloud Stream migration** — consumers moved from `@KafkaListener` to binder-agnostic
  functional `Consumer<String>` beans (broker is now a configuration choice).
- **Outbox reconciler** — outbox rows are marked `SENT`/`processed_at` once published, with a
  scheduled stale-sweeper (`retry_count` / `error_message`) for publish-health visibility.
- **Inbox idempotency** — `eventId`-keyed dedup; mediator pipeline for order/product, direct for payment.
- **Mediator/CQRS rollout** — order & product converted to commands/queries + handlers; added
  Validation, Transaction, and Performance pipeline behaviors.
- **DB-backed logging** — slf4j writers replaced by detailed `request_logs` / `exception_logs`; an
  HTTP request-logging filter covers the n-layered payment-service.
- **Fix:** `MediatorAutoConfiguration` is now ordered after the transaction-manager auto-config, so
  `TransactionBehavior` is actually created — restoring true transactional-outbox atomicity.
- **Developer experience** — root `Makefile`, `EVENT_SYSTEM.md`, and this README.

---

## 📝 Notes

- This is a **learning project**: actuator endpoints are fully exposed and some defaults favour
  visibility over hardening — tighten before any real deployment.
- The outbox/inbox tables grow unbounded; a retention/purge job is the recommended next step.
- For the deep mechanics of the event system, read **[EVENT_SYSTEM.md](EVENT_SYSTEM.md)**.

---

<p align="center">
  <sub>Built by <b>Ömer Ekmen</b> · Software Engineer · Mathematics Graduate — Turkcell GYGY 5.0</sub>
</p>
