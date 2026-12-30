# Verification report — 30 December 2026
## Summary
The application was exercised on a native local stack because Docker is unavailable in the creation workspace. All eight Spring Boot/Gateway processes ran using real dependency JARs; PostgreSQL 16.8, Redis 7.4.2 and Apache Kafka 3.9.0 ran as real native processes. No core backend response or benchmark result was mocked.

| Check | Observed result |
|---|---|
| Java version | OpenJDK 21.0.13.1 |
| Java main sources | PASS — 26 compiled with Java 21 compiler and real Spring dependency JARs |
| Java test sources | PASS — 8 test source files compiled |
| JUnit tests | PASS — 10/10 executed, including real PostgreSQL inventory concurrency and compensation |
| Testcontainers integration | Not run: Docker CLI/daemon unavailable; native PostgreSQL integration equivalent executed separately |
| React TypeScript + Vite | PASS — 1,577 modules transformed |
| PostgreSQL Flyway migrations | PASS — all seven service databases migrated, including trigram search and request fingerprint |
| Native application health | PASS — eight service health endpoints UP |
| Real API checkout smoke (via Gateway) | PASS — registration, login, role separation, addresses, wishlist, cart, idempotency with changed-body rejection, successful and declined Saga payments, review and refresh |
| Browser | PASS — real storefront, confirmed checkout, admin analytics/inventory, mobile layout without horizontal overflow; zero page errors |
| OpenAPI | PASS — all seven business services returned OpenAPI 3.1 JSON |
| Docker Compose | Not run: Docker CLI/daemon unavailable |
| Full Maven reactor/package | Not completed: dependency relay remained slow; direct compilation and execution used real downloaded JARs as a separate verification path |
| Kubernetes/Jenkins/AWS | Configuration provided, not deployed |

## Database concurrency
The native JUnit test submitted 20 reservation requests through ten concurrent workers for five available units. Five reservations succeeded, 15 failed, stock reached zero and the outbox recorded the correct events. Repeated cancellation (including a new event ID for the same order) restored exactly one unit. The test uses real PostgreSQL transactions, controller code and outbox persistence; the unused Kafka publisher is mocked in this isolated test. The real Kafka broker was exercised separately by the API smoke.

## Actual performance measurements
Native local test, loopback connections, real Java services, PostgreSQL 16.8/Redis 7.4.2/Kafka 3.9.0. Both benchmarks bypass the gateway to isolate the target service and avoid its rate limit. Java processes used -XX:ActiveProcessorCount=2 and -Xmx400m. These are small, exploratory local experiments, not production-scale or universally transferable results.

### Search caching
Same disposable database with the 12 functional seed products plus 10,000 synthetic benchmark products; repeated six query phrases; two warm instances (cache off and cache on), alternating arms, five rounds of 60 requests per arm, four concurrent workers.

| Measure | No Redis caching | Redis cache enabled |
|---|---:|---:|
| Requests (successful) | 300 | 300 |
| Median | 17.263 ms | 16.735 ms |
| p95 | 51.878 ms | 46.505 ms |
| Mean | 21.607 ms | 20.058 ms |

**Measured p95 reduction: 10.36%.** The ~40% hypothesis was not reached under this setup. The measured query plan used the products_name_trgm_idx bitmap index scan; execution time 3.110 ms for that specific query. This is not evidence that all search paths use an index.

### Checkout concurrency
Real Saga confirmation, 30 orders in each arm, ten workers, one warmup outside each timed interval, constant inventory replenished to 1,000 before each arm. Only the order-service Hikari pool was changed from 5 to 16; other pools remained at 5. Consecutive trials reused the database and broker, so accumulated data and warming can influence results. This is not an isolated index benchmark.

| Measure | Order pool 5 | Order pool 16 |
|---|---:|---:|
| Confirmed | 30/30 | 30/30 |
| Failures | 0 | 0 |
| Elapsed | 7.613 s | 6.692 s |
| Confirmed orders per second | 3.941 | 4.483 |
| Terminal p95 | 3,634.110 ms | 2,493.270 ms |

**Measured throughput ratio: 1.14× (approximately 13.8% more orders per second).** The 1.5× hypothesis was not reached. Terminal p95 improved by about 31.4% in the same trial. Repeat on clean equivalent environments before making any generalized performance claim.

## Evidence
See [browser smoke output](verification/browser-smoke.txt), [OpenAPI summary](verification/openapi-summary.json), and the actual [JUnit output](verification/junit-native.txt), [API smoke output](verification/api-smoke.txt), [frontend build output](verification/frontend-build.txt), [native health results](verification/native-health.json), [search observations](verification/native-search.json), [query plan](verification/catalog-plan.txt), and [pool-5](verification/native-checkout-pool5.json) / [pool-16](verification/native-checkout-pool16.json) checkout trial JSON. Scripts in benchmarks/ allow repeating the experiments; k6 scripts are also provided for separate load testing on a Docker-capable machine.

## Remaining deployment checks
Run `mvn -B clean verify` using a full Java 21 JDK on a normal network, then `docker compose up -d --build`. Run `python3 scripts/smoke.py`, `python3 scripts/browser_smoke.py` and the supplied benchmark protocol. Docker image packaging, Compose wiring, Testcontainers and Jenkins/AWS deployments were not verified in this workspace.
