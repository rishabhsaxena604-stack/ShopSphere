# Reproducible performance protocol
Native trial results are recorded in ../docs/VERIFICATION.md; they missed both original targets. The procedures below remain the recommended reproducible k6 workflow. Install k6 locally and start the Compose stack. Run on an isolated machine, record CPU/RAM, image versions, VUs, duration, database row counts, and errors. Never run against production. Use the same dataset and workload for each arm. The 12-item default seed is a functional seed, not representative of a large catalog.

For a more representative catalog use `docker compose exec -T postgres psql -U shopsphere -d catalog < benchmarks/seed_catalog.sql`. Do this before both arms; keep benchmark writes disabled while testing search. Run the query plan script in the catalog DB.

## Search caching
1. Set CACHE_ENABLED=false in .env; recreate catalog with docker compose up -d --force-recreate catalog.
2. Warm up with `k6 run -e DURATION=15s -e RUN=warmup benchmarks/search.js`.
3. Run `mkdir -p benchmarks/results; k6 run -e RUN=baseline benchmarks/search.js`.
4. Set CACHE_ENABLED=true, recreate catalog, warm the same six queries, then `k6 run -e RUN=optimized benchmarks/search.js`.
5. Run `python3 benchmarks/compare.py benchmarks/results/search-baseline.json benchmarks/results/search-optimized.json`. Repeat five times and report medians plus error rates. Gateway limits requests per source IP; a 429 invalidates the comparison. For isolated benchmarking, temporarily increase gateway rate limit equally in both arms.

## Concurrent checkout
1. Use a new isolated stack; set DB_POOL_SIZE=4 (baseline), then recreate services. Authenticate admin and set stock for product 10000000-0000-0000-0000-000000000001 to 1000000 via PUT /api/admin/inventory.
2. Run `k6 run -e RUN=baseline -e VUS=10 benchmarks/checkout.js`. Record terminal confirmations/second, p95 saga latency, failures.
3. Reset volumes to the same initial state, set DB_POOL_SIZE=16, restore stock, recreate the stack. Use exactly the same VUs/duration and repeat using RUN=optimized.
4. Compare using `python3 benchmarks/compare.py benchmarks/results/checkout-baseline.json benchmarks/results/checkout-optimized.json`. The comparison isolates connection-pool sizing, not an index-only causal claim. Use a separate index experiment with representative data and EXPLAIN (ANALYZE, BUFFERS). Report errors and repeat at several concurrency levels.
5. The 40% latency reduction and 1.5x throughput are hypotheses, not results. Native exploratory trials measured 10.36% p95 search improvement and 1.14× checkout throughput; see docs/VERIFICATION.md. No k6 run was performed.

## Alternative native HTTP benchmark scripts
Run two instances of the catalog against the same seeded PostgreSQL database, one with CACHE_ENABLED=false and one true. Use `python3 benchmarks/native_search.py --baseline http://localhost:8082 --cached http://localhost:8083 --out benchmarks/results/native-search.json`. The script warms both, alternates arms, and records individual actual latencies.

With a disposable full stack, run `python3 benchmarks/native_checkout.py --auth http://localhost:8081 --order http://localhost:8085 --out benchmarks/results/native-checkout.json`. Use direct exposed local service ports or port-forwards, and reset stock and data between pool configurations. This is an exploratory HTTP throughput test, not a substitute for a capacity test with controlled infrastructure.
