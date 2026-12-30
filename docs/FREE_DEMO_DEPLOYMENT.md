# Zero-budget live demo

This guide preserves the real Java services, PostgreSQL, Redis and Kafka. It is not a static frontend alternative. No cloud account is provisioned by these scripts.

## Choice A: Oracle Cloud Always Free VM (subject to account eligibility and capacity)

- Create an account at https://www.oracle.com/cloud/free/. Keep it on the free tenancy and do not upgrade to paid capacity.
- Confirm the current Always Free allocations at https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm. As checked on 30 December 2026 the A1 allocation is 2 OCPUs and 12 GB total memory. The region must have free capacity. Free idle instances can be reclaimed.
- Choose an Always Free-eligible Ubuntu ARM VM and boot/storage size inside the available free allowance. Do not provision paid extras. Check ARM64 image availability before building; the ARM deployment has not been tested.
- Connect with your own SSH credentials, install Docker Engine and the Compose plugin using official instructions (https://docs.docker.com/engine/install/ubuntu/), and copy/extract the repository. Do not place private keys or credentials in the repository.
- Start the low-traffic demo below. Keep SSH restricted to your IP; do not expose internal service ports.

## Choice B: Existing laptop (no cloud account needed)

Use Docker Desktop on your own computer. This requires the computer to stay online. No paid hosting is required for local testing.

## Start the complete stack

Use a fresh deployment directory **without an existing .env**. Use Python 3 (on Windows, replace python3 with py).

```sh
python3 scripts/init-demo-env.py
docker compose -f compose.yaml -f compose.demo.yaml config --quiet
docker compose -f compose.yaml -f compose.demo.yaml --parallel 1 build
docker compose -f compose.yaml -f compose.demo.yaml up -d
docker compose -f compose.yaml -f compose.demo.yaml ps
python3 scripts/smoke.py
```

The optional demo manifest caps runtime memory; it has been checked for YAML syntax, not deployed or load tested. Sequential image builds can take time on a 2-core VM. All eight services, Kafka, PostgreSQL, Redis, the frontend and observability remain present. Actual memory use and ARM compatibility must be verified.

The base Compose manifest binds published application ports to loopback by default. On an SSH-accessible VM, you can use SSH port forwarding to inspect the service privately before making a demo public.

## Temporary HTTPS demo link

Install cloudflared from https://developers.cloudflare.com/cloudflare-one/connections/connect-networks/downloads/ on the host running Docker. Start a Quick Tunnel to the **frontend only**:

```sh
cloudflared tunnel --url http://127.0.0.1:3000
```

The service prints a temporary HTTPS link. Follow the official documentation for optional email allowlisting: https://developers.cloudflare.com/tunnel/get-started/quick-tunnels/. Prefer an allowlist and test accounts. The link changes at restart and disappears when the tunnel stops; do not market it as stable production hosting.

Set CORS_ORIGIN in .env to the exact generated HTTPS origin (no trailing slash), then recreate gateway in another terminal:

```sh
docker compose -f compose.yaml -f compose.demo.yaml up -d --force-recreate gateway
```

Verify product browsing, register with a disposable email, successful/failed sandbox checkout and administrative authorization from the actual HTTPS link. Do not enter real payment, shipping or personal data. Share the demo only after checking it works. The generated administrator password is stored privately in .env, not the default from the README. Keep it secret.

For persistent hosting with a stable HTTPS URL use a verified domain and authenticated reverse proxy or named tunnel; domain costs may apply. Do not expose PostgreSQL, Redis, Kafka, direct Java service ports, monitoring or secrets.

## Verification boundaries

No Oracle account has been connected and no cloud VM or public link is provisioned. Docker deployment has not been tested in the creation environment. This is a deployment preparation path, not proof of free capacity, uninterrupted uptime, security certification, or a deployment guarantee.
