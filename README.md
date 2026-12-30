# ShopSphere
A production-oriented Java full-stack portfolio project — responsive storefront, role-based admin portal, independently deployable services and a Kafka checkout saga.

> **Verification status:** this repository is a portfolio implementation, not a production-certified system. All eight services and real checkout were verified on native PostgreSQL, Redis and Kafka processes; Docker packaging and cloud deployment remain unverified. See [VERIFICATION.md](docs/VERIFICATION.md). No benchmark values are invented.

## Quick start
Prerequisites: Docker Engine with Compose v2, sufficient memory (recommend 12–16 GB), and network access for container/dependency pulls.

```sh
cp .env.example .env
docker compose up -d --build
docker compose ps
```
Open **http://localhost:3000**. Gateway: http://localhost:8080. Prometheus: http://localhost:9090. Grafana: http://localhost:3001 (admin / password from .env). First build can take several minutes. Wait for service startup, then register a customer or use the demo admin:
- Email: admin@shopsphere.local
- Password: AdminDemo123! (only when DEMO_ADMIN_PASSWORD is left at example value)
- Customer: create your own account in the UI. No hard-coded customer token or card information.

To stop: `docker compose down`. To reset all local data deliberately: `docker compose down -v` (destructive).

## Architecture
```mermaid
flowchart LR
  UI[React / Nginx] --> GW[API Gateway]
  GW --> A[Auth / User]
  GW --> P[Catalog]
  GW --> C[Cart / Wishlist]
  GW --> O[Orders]
  GW --> I[Inventory]
  GW --> Y[Payment]
  GW --> N[Notification]
  O -->|REST quote| P
  P --> R[(Redis)]
  GW --> R
  O <--> K[(Kafka)]
  I <--> K
  Y <--> K
  N <--> K
  A --> ADB[(Auth DB)]
  P --> PDB[(Catalog DB)]
  C --> CDB[(Cart DB)]
  O --> ODB[(Order DB)]
  I --> IDB[(Inventory DB)]
  Y --> YDB[(Payment DB)]
  N --> NDB[(Notification DB)]
```

| Runtime | Responsibility |
|---|---|
| gateway | Routing, CORS, correlation IDs, Redis rate limiting |
| auth | Register/login, refresh rotation, roles, profile, addresses |
| catalog | JPA product entity, search/filter, reviews, Redis cache, product CRUD |
| inventory | Concurrent reservation, compensation, admin stock/alerts |
| cart | Persistent cart and wishlist |
| order | Authoritative quotes, idempotent checkout, saga state and analytics |
| payment | Deterministic sandbox payment (success/decline); no payment card data |
| notification | Persistent in-app order notifications |

See [architecture, ER diagram and sequence diagram](docs/ARCHITECTURE.md), [REST API](docs/API.md), and [AWS deployment](docs/AWS_DEPLOYMENT.md).

## Stack
Java 21 · Spring Boot 3.4.5 · Spring Cloud 2024.0.1 · Spring Security · Spring Data JPA/Hibernate · JdbcTemplate · Flyway · PostgreSQL 16 · Redis 7 · Apache Kafka 3.9 · Resilience4j · React 18 · TypeScript · Tailwind CSS 3 · Maven · Docker · Kubernetes · Jenkins · Prometheus/Grafana · JUnit/Mockito/Testcontainers · OpenAPI 3.

## Features to demonstrate
1. Browse and search seeded products, view details and reviews.
2. Register, sign in and create a shipping address.
3. Add items to wishlist/cart, adjust quantities, checkout with sandbox success.
4. Poll order status as Kafka workflow completes; open order history and account notifications.
5. Repeat checkout with sandbox payment failure; verify CANCELLED and inventory release.
6. Sign in as admin, inspect revenue chart, stock alert filter, create/edit products, update shipping status and view customers.

Images are downloaded from Unsplash and included locally for reproducible demo presentation; see [image credits](docs/IMAGE_CREDITS.md). They are illustrative, not brand representations.

## Screenshots
These screenshots were captured against the real running Java/Kafka/PostgreSQL stack. The admin revenue and order totals contain sandbox/demo and benchmark transactions, not actual sales.

![Live desktop storefront](docs/screenshots/desktop.png)

- [Mobile storefront](docs/screenshots/mobile.png)
- [Cart](docs/screenshots/cart.png) · [Checkout](docs/screenshots/checkout.png) · [Confirmed order](docs/screenshots/confirmed-order.png)
- [Admin analytics](docs/screenshots/admin-dashboard.png) · [Admin inventory](docs/screenshots/admin-inventory.png)

Reproduce the browser workflow with `python3 scripts/browser_smoke.py` (install Playwright and Chromium first).

## Development and testing
Java: `mvn -B clean verify` (Java 21 and Maven 3.9+). Testcontainers integration tests require Docker; they skip when unavailable. React: `cd frontend && npm ci && npm run build`. For dev with a running Gateway: `npm run dev`.
- `python3 scripts/smoke.py` expects the real running stack.
- See [benchmark protocol](benchmarks/README.md) for search p95 and checkout throughput experiments.
- Swagger docs: forward a service port or access `/v3/api-docs` inside the network; route-specific details in docs/API.md.
- Prometheus scrapes service actuators and Grafana loads a provisioned dashboard.

## Performance evidence
| Hypothesis | Measurement status |
|---|---|
| ~40% reduction in product search latency | **10.36% p95 reduction** (51.878 → 46.505 ms; 300 requests per arm) |
| ~1.5x higher concurrent order processing | **1.14×** (3.941 → 4.483 confirmed orders/s; 30/30 confirmed per arm) |

Both targets were missed in the native local trials. Report the measured values only with their workload and environment qualifications. Raw measurements, SQL query plan and limitations are in [docs/VERIFICATION.md](docs/VERIFICATION.md). The k6 protocol is also supplied for a clean, matched-environment benchmark.

## Deployment
For remote development without local Docker or disk space, see [GitHub Codespaces demo](docs/CODESPACES_DEMO.md). This uses the real stack and has a limited free quota; it is not always-on hosting.

For a zero-budget, low-traffic public demonstration, see [free demo deployment](docs/FREE_DEMO_DEPLOYMENT.md). The optional profile and secret initializer are included; external deployment remains unverified.

Local Docker Compose includes the gateway, seven business services, frontend, PostgreSQL, Redis, Kafka, Prometheus and Grafana. Kubernetes manifests and S3 CloudFormation template are under infra/k8s. AWS EKS/RDS/MSK/ElastiCache/ECR/ALB deployment steps and secure-secret considerations are in docs/AWS_DEPLOYMENT.md. Jenkinsfile builds, tests and launches a disposable local stack.

## Known limitations / production hardening
- Payment is a built-in deterministic sandbox, not a third-party payment gateway. No real card data is accepted.
- Single local DB host/broker, common local DB principal, shared JWT HMAC key, no TLS inside local Compose. Use per-service credentials, TLS, asymmetric JWT keys, private networks and hardened secrets in real deployment.
- Saga uses at-least-once events, outbox and deduplication; no automated stuck-saga reconciliation, refund workflow, schema registry or DLT replay CLI.
- Idempotency keys use canonical request fingerprints to reject changed requests; the browser checkout key is not persistent across reloads.
- Cache-version invalidation can be delayed by Redis outages; TTL bounds ordinary stale data. No distributed cache stampede lock.
- Shipping, reviews and in-app notifications are functional APIs, not integrated courier, email or verified-purchase systems. Product and stock creation are separate admin operations.
- Product search is text/category/sort with pagination, not a full search engine; admin charts are simple daily bars with hover values, and customer management is read/search only.
- Security threat modeling, penetration test, production scale, external cloud provisioning, production-scale benchmarks and container/cloud verification remain to be done.
- User access tokens are in sessionStorage for demo simplicity; a production refresh cookie design and CSP are recommended.
- Native runtime and API smoke passed; a full Maven reactor build and Docker Compose packaging are still required before confirming the documented container deployment.
- Public product images represent demo goods; no real commerce, refunds, tax, logistics or billing.

## Interview prep
[68 project-specific interview questions and answers](INTERVIEW_GUIDE.md) explain implementation, trade-offs, failures and verification boundaries.
