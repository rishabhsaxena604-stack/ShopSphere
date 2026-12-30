# ShopSphere: project-specific interview guide
Use this as an explanation of the implementation, not a claim of measured performance or production experience. The project is portfolio work; distinguish what is implemented from what was tested.

## Java and Spring Boot
1. **Why Java 21?** LTS baseline, records for immutable event and request DTOs, modern switch expressions and stable JVM tooling. The project does not claim virtual-thread performance; concurrency is managed by server threads, JDBC pools and Kafka.
2. **Why Maven multi-module?** Shared dependency management and a reproducible reactor build, yet each runtime has its own executable JAR and Dockerfile. A monorepo simplifies refactoring; independent release pipelines can evolve later.
3. **What's the role of Spring Boot auto-configuration?** It wires the web server, JDBC datasource, JPA, Kafka, validation and metrics from starters/properties. Each service supplies only domain-specific beans and migrations.
4. **Why constructor injection?** Dependencies are explicit and can be mocked in tests. Required beans cannot silently be null; it also supports immutability.
5. **Where are SOLID principles used?** OrderWriter owns the transaction, CatalogClient owns the remote quote, EventBus owns the outbox and SecurityConfig applies policy. Controllers still contain SQL; a larger codebase should extract repositories and use cases.
6. **What is a record?** A compact immutable data carrier with generated accessors/equality. Event and Line records make the inter-service contract explicit; mutable JPA entities still use classes.
7. **Why BigDecimal?** Binary floating point cannot reliably represent monetary decimals. Order totals are calculated from authoritative prices and quantity; DB column scale is two decimals.
8. **How are API requests validated?** Jakarta validation annotations on request records plus explicit domain checks, including distinct products and maximum key length.
9. **What does @Transactional actually do?** A proxy opens/commits/rolls back a local DB transaction around public bean methods. OrderWriter is separate to avoid self-invocation bypassing the transaction proxy.
10. **How is exception handling centralized?** RestControllerAdvice maps invalid input, domain statuses and constraint conflicts into predictable JSON without leaking SQL details.

## Microservices and communication
11. **Why eight services?** Gateway, identity, catalog, stock, cart, orders, payment and notifications have distinct responsibilities and data ownership. At this scale a modular monolith would be simpler operationally; microservices are used to demonstrate distributed patterns.
12. **What does Gateway do?** Routes paths to services, rate-limits via Redis, sets correlation IDs and CORS. Authentication is enforced again in each resource server, not trusted to the network alone.
13. **Why database-per-service?** Isolates ownership and migrations, prevents cross-domain joins and permits independent schema evolution. The local demo shares a PostgreSQL server but uses seven databases.
14. **How does checkout obtain accurate pricing?** Order calls CatalogClient over REST, validates each active product and creates an immutable price snapshot. It does not accept price from the browser.
15. **Why use synchronous REST for quotes?** The caller needs the answer to calculate amount before accepting order. Kafka is used when a workflow may proceed asynchronously.
16. **What is an idempotency key?** A unique client-generated value scoped to user; the orders unique constraint rejects repeated inserts and returns the existing order. A canonical SHA-256 request fingerprint rejects mismatched reuse with HTTP 409, even if concurrent requests race. Item order does not affect the fingerprint.
17. **How is a timeout handled?** Catalog has connection/read deadlines, retry and circuit breaker. If unavailable, checkout responds 503 and does not create an order.
18. **What is eventual consistency?** The initial order is PENDING while other services reserve stock and simulate payment; customer polls status instead of assuming success.
19. **How would you trace an order?** Correlation ID in HTTP responses/log MDC and event payload; the order UUID follows the entire saga. Production would add distributed tracing spans and log aggregation.
20. **What is the service discovery strategy?** Docker Compose DNS and Kubernetes Services resolve stable names. No Eureka dependency is needed for Kubernetes-native discovery.

## Kafka and distributed transactions
21. **What is a Kafka topic?** An append-only logical stream; shopsphere.events.v1 holds order domain events. Consumers subscribe using distinct service group IDs.
22. **How are partition keys chosen?** Order ID. All records for one order are written to the same partition, preserving broker record order within that partition.
23. **What is a consumer group?** A set of instances sharing partition assignments. Inventory, payment, order and notification have independent groups to receive relevant events.
24. **Does Kafka guarantee exactly once end-to-end?** No. Kafka producer idempotence is scoped to broker delivery; local receipt IDs and transactional writes provide duplicate-safe business processing.
25. **Why transactional outbox?** A DB commit and Kafka send cannot be atomic without additional coordination. Order plus event payload are in the same DB transaction; relay publishes pending events afterwards.
26. **What if relay crashes after Kafka acknowledgement?** The outbox row remains unpublished and is sent again. The consumer's processed_event unique ID prevents reapplying its effects.
27. **What if a consumer crashes before committing?** Its business update and receipt roll back together; Kafka record redelivers. A commit-before-offset crash will redeliver but receipt deduplication handles it.
28. **What is a DLT?** A topic storing records that still fail after configured retries. It provides diagnosis/replay, not automatic correction of business failures.
29. **Why use the Saga pattern?** Cross-DB transaction spans inventory and payment without XA. Each local transaction emits a result and compensation releases stock when payment fails.
30. **What is the happy path?** OrderCreated → InventoryReserved → PaymentCompleted → OrderConfirmed → NotificationRequested.
31. **What is the inventory failure path?** InventoryReservationFailed triggers CANCELLED, OrderCancelled and notification; no stock was mutated because validation occurred before updates.
32. **What is payment failure compensation?** PaymentFailed changes the order to CANCELLED; Inventory consumes OrderCancelled, marks reservation released and increments available stock once.
33. **What protects status transitions?** Conditional UPDATE WHERE status matches expected predecessor. Admin only transitions confirmed→shipped→delivered.
34. **How do you handle poisoned events?** Error handler retries three times then forwards to DLT. Operator must investigate and replay using original event UUID; timeout/reconciliation automation is not implemented.
35. **Choreography versus orchestration?** This is choreography with an order state machine. An orchestrator would explicitly command steps and track deadlines, improving centralized visibility at the cost of coupling.

## Redis and PostgreSQL
36. **Where is Redis used?** Product detail and search cache-aside plus distributed gateway rate limiting. PostgreSQL remains the source of truth.
37. **What is cache-aside?** Check Redis first; when missing load DB, then cache serialized output with TTL. Cache failures fall back to DB for reads.
38. **How is cache invalidation done?** Catalog edits increment a cache namespace version. Old keys expire independently. If Redis is unavailable during invalidation, stale reads may persist until TTL; stronger consistency needs a durable invalidation event.
39. **How is cache effectiveness monitored?** Micrometer hit/miss/error counters exposed via Prometheus; Grafana ratio and k6 p95 compare actual requests.
40. **How would you verify 40% latency improvement?** Use matched warmed workloads with caching disabled and enabled, repeat and compare p95 while checking failures. The native local trial measured p95 51.878 → 46.505 ms (10.36% lower), below the 40% target. Cite the 300 requests per arm and four-worker workload. See docs/VERIFICATION.md.
41. **What SQL indexes are included?** Product category/price partial index, trigram GIN search indexes, review product lookup, order user/time and status/time, and partial pending outbox index.
42. **Why pg_trgm?** Leading-wildcard ILIKE usually cannot use a standard B-tree; trigram GIN supports substring matching. It adds write/storage overhead.
43. **What is EXPLAIN ANALYZE?** It executes a query and reports actual plan, row counts and timing; BUFFERS shows cache/page reads. Tiny seed data may favor sequential scans.
44. **How is inventory concurrency controlled?** SELECT FOR UPDATE locks rows in sorted product ID order; stock is validated before all deductions, and CHECK constraints prevent negative values.
45. **Optimistic versus pessimistic locking?** Optimistic versions detect conflicting writes; pessimistic locks serialize contested stock. High-conflict checkout favors short pessimistic transactions in this implementation.
46. **Why HikariCP?** Reuses DB connections, bounds concurrency and avoids expensive setup per request. Too many connections can overwhelm PostgreSQL.
47. **How to test 1.5x concurrent order processing?** Compare confirmed sagas per second at matched load and stock, report terminal p95 and failures. The native trial compared order Hikari pools of 5 and 16: 3.941 → 4.483 confirmed orders/s (1.14×), with 30/30 confirmations per arm. It is a pool-sizing experiment, not a causal index-only result or a production benchmark.
48. **Why Flyway?** Version-controlled migrations bring schema and data to known versions; migration history prevents accidental reapplication.
49. **Why JPA and JDBC together?** Product detail uses Spring Data JPA mapping; SQL-heavy CRUD, outbox relay and pessimistic locking use JdbcTemplate for explicit control. Both use the same transaction manager in each service.
50. **What is N+1?** Fetching a parent list followed by one query per related row; this design uses explicit flat SQL and batch-like list reads. Checkout performs one remote quote per distinct product, which is a network N+1 trade-off; a batch quote API would improve it.

## Security, DevOps, testing and design
51. **How is JWT generated?** Auth issues HS256 access tokens with subject, issuer, expiration and roles. Each service independently verifies signature and expiration.
52. **Why refresh tokens?** Access tokens are short-lived; the hashed opaque refresh token rotates atomically on use, reducing exposure. Token family replay detection is a future enhancement.
53. **How are passwords stored?** BCrypt cost 12 with per-password salt; raw passwords are not stored. Auth endpoints are rate-limited through the gateway.
54. **How is authorization different from authentication?** Identity is the JWT principal; access permissions require matching role and resource owner. Admin routes use ROLE_ADMIN, customer queries use subject UUID.
55. **How do you avoid SQL injection?** All user values bind as parameters; the ORDER BY expression is selected from a fixed allowlist, not concatenated from raw input.
56. **Why no real cards?** A deterministic sandbox simulates success/decline without PCI data. Real integration would use a provider-hosted checkout and signed webhooks.
57. **What are the limitations of sessionStorage?** Tokens are exposed to malicious script on the page; no third-party scripts are bundled, but production should prefer secure HttpOnly refresh cookies, CSP and threat review.
58. **What does the Docker build do?** Multi-stage Maven build produces the service JAR; runtime image has only JRE and runs as a non-root user. Frontend builds TypeScript and serves static assets via Nginx.
59. **What is Docker Compose for?** Local consistent infrastructure and DNS with persistent PostgreSQL/Kafka volumes; it is not high availability production orchestration.
60. **What is a Kubernetes readiness probe?** It determines whether a pod receives traffic; liveness checks restart unhealthy pods. Services give stable DNS to changing replicas.
61. **How would you deploy AWS?** EKS workloads in private subnets, RDS, private MSK/ElastiCache, ECR images, ALB TLS ingress and S3 private assets delivered via CloudFront. The blueprint requires real account provisioning and secret configuration.
62. **How does Jenkins validate a release?** Maven verify, web build, Docker Compose launch, real API smoke tests and archive; cloud promotion is a documented next step, not executed.
63. **What should tests cover?** Unit tests for duplicate handling and failure branches; Testcontainers for concurrent DB writes; smoke API workflow for success/failure, authorization and idempotency; k6 for performance.
64. **What is a useful Grafana dashboard?** Rate, errors, latency, cache hit ratio, DB connections and JVM memory; add consumer lag, outbox age and business saga latency alerts for real operations.
65. **How would you scale?** Scale stateless pods subject to DB limits and Kafka partition count; cache reads, batch quote calls, monitor hot partitions and use HPA. Stock contention remains fundamentally serialized per product.
66. **What are your biggest trade-offs?** Portfolio simplicity: single broker/local DB host, shared HMAC key, choreography and direct SQL, sandbox rather than financial integration. Clearly state these are not production certifications.
67. **How do you handle a stuck checkout?** Inspect order state, processed_event table, outbox and DLT using order ID; verify payment and inventory, replay safely. Reconciliation with timeouts and alerting must be added before actual commerce.
68. **How do you explain the project in 90 seconds?** ShopSphere is a Java 21/React e-commerce microservice implementation. Gateway and JWT protect independently deployable services. Checkout validates prices, writes an order/outbox, reserves inventory and handles sandbox payment through Kafka saga; failure compensates inventory. Redis caches catalog queries, PostgreSQL enforces constraints, and Compose/Kubernetes/Jenkins provide a reproducible deployment path. Explain measured build/test evidence honestly.
