# Auth Service Load Test (Register) Tutorial

This guide shows how to run the **k6 register load test** implemented in `load-test/k6/auth-load.js`.

## Prerequisites

- **k6 installed**:

```bash
k6 version
```

- **Auth service running on your host** at `http://localhost:8081`:

```bash
curl -sS "http://localhost:8081/actuator/health" | head -n 20
```

If you run the project via docker-compose:

```bash
docker compose -f environments/docker-compose.yml up -d
```

If you also want to run the **login** scenario later, you can seed users (this script **only registers users**; it does not call `verify-otp`):

```bash
BASE_URL=http://localhost:8081 \
USER_COUNT=200 \
PASSWORD=password123 \
OUTPUT=load-test/data/users.json \
./load-test/seed-users.sh
```

## Run the register load test

From the repo root (`interview/`), run:

```bash
BASE_URL=http://localhost:8081 \
SCENARIO=register \
TARGET_RPS=50 \
DURATION=1m \
k6 run load-test/k6/auth-load.js
```

## What each variable means

- **`BASE_URL`**: where the auth service is reachable (default is `http://localhost:8081`).
- **`SCENARIO`**: which test to run. Use `register` to hit `POST /auth/register`.
- **`TARGET_RPS`**: target request rate (requests per second).
- **`DURATION`**: how long to generate load (examples: `30s`, `1m`, `5m`).

## Expected output (how to read it)

At the end, the script prints a summary similar to:

- **Scenario**: should be `register`
- **Target**: your requested `TARGET_RPS` and `DURATION`
- **Achieved**: actual req/s delivered by k6
- **p95**: 95th percentile latency in ms
- **Failed**: error percentage

If k6 exits non-zero, it usually means **a threshold failed** (latency/throughput/error-rate).

## Common issues

### `Achieved` is much lower than `Target`

- The service may be saturated (CPU/DB/Redis).
- k6 may need more VUs; the script caps `preAllocatedVUs` and `maxVUs` based on `TARGET_RPS`.

### Warning: `listen tcp 127.0.0.1:6565: bind: address already in use`

- Something else is using port `6565` locally.
- The test usually still runs; if it blocks, stop the other process and rerun.

## Variations

Run a quick smoke test:

```bash
BASE_URL=http://localhost:8081 \
SCENARIO=register \
TARGET_RPS=20 \
DURATION=30s \
k6 run load-test/k6/auth-load.js
```

Run a heavier test:

```bash
BASE_URL=http://localhost:8081 \
SCENARIO=register \
TARGET_RPS=200 \
DURATION=2m \
k6 run load-test/k6/auth-load.js
```

