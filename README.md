# Got You Next Time

Got You Next Time helps friends split purchases they already made. It syncs transactions through Plaid, suggests purchases a group may want to share, and shows who should pay whom. A purchase enters the group ledger when someone shares it or confirms a suggestion. Friends can also enter cash purchases and other expenses manually.

[Watch the 80-second product tour](docs/got-you-next-time-demo.mp4)

## Demo · Three Friends Road Trip

Jamie Chen, Noor Patel, and Eli Rivera each synced a separate Plaid Sandbox checking account. Each person shared 10 purchases with the group and kept one personal purchase out of the ledger. The group split **30 expenses totaling $1,275.12** equally among the three friends.

### 1. Connect and sync a test bank

**Connect a bank** opens Plaid Link. The screenshot shows Noor finding First Platypus Bank in Sandbox mode. The demo used three custom Sandbox accounts with preset purchases, provisioned through Plaid’s Sandbox API and synced by Got You Next Time. [Plaid custom Sandbox accounts](https://plaid.com/docs/sandbox/user-custom/)

![Noor’s Plaid Link institution picker showing First Platypus Bank and the Sandbox mode banner](docs/demo/sandbox-00-plaid-link.jpg)

### 2. Jamie shares a purchase from Activity

Jamie’s Activity shows 11 synced purchases ready to review. Jamie selects **Share** on a **$52.68** coffee charge, chooses the road trip group, and adds it as an equal split.

<p>
  <img src="docs/demo/sandbox-01-jamie-activity.jpg" alt="Jamie’s Activity showing a connected checking account and the $52.68 coffee charge" width="330">
  <img src="docs/demo/sandbox-02-jamie-share.jpg" alt="Jamie’s share dialog with the road trip group and an equal split selected" width="330">
</p>

### 3. Noor reviews a suggestion

When Noor syncs her **$31.64** coffee purchase, Got You Next Time suggests the same group. The inbox shows the reasons, including that the group has shared a purchase from the same merchant. Noor confirms the suggestion and the charge becomes a shared expense.

![Noor’s Suggestion inbox with a $31.64 coffee purchase, the reasons it was suggested, and controls to accept or reject it](docs/demo/sandbox-03-noor-suggestion.jpg)

### 4. The group sees who owes whom

Jamie’s view shows the 30 shared expenses, including Eli’s **$24.45** firewood purchase. Eli’s view shows the group’s balances and both suggested transfers. Eli can mark his own payment as paid after sending it outside Got You Next Time.

<p>
  <img src="docs/demo/sandbox-04-jamie-ledger.jpg" alt="Jamie’s shared ledger showing 30 entries and Eli’s itemized expenses" width="330">
</p>

![Eli’s settlement view showing all three balances and who pays Jamie](docs/demo/sandbox-05-eli-settlement.jpg)

Both demo transfers are still open. Jamie is owed **$254.16** in total.

| Who pays | Who receives | Amount |
| --- | --- | ---: |
| Eli Rivera | Jamie Chen | $227.69 |
| Noor Patel | Jamie Chen | $26.47 |

## What it does

- Connects sandbox bank accounts and synchronizes transactions through Plaid
- Learns from merchant history, category, amount, confirmations, and rejections
- Supports equal, exact, and percentage expense splits with integer-cent accounting
- Shows group balances and suggests a compact set of payments to settle them
- Protects every user-scoped operation with signed access and refresh tokens
- Exposes health, metrics, structured logs, and correlation IDs for operations

## Architecture

```mermaid
flowchart LR
    Person[Browser] -->|HTTPS / JWT| UI[React + Vite]
    UI -->|REST / JSON| API[Spring Boot API]
    API -->|JPA + Flyway| DB[(PostgreSQL)]
    API -->|Link, sync, webhooks| Plaid[Plaid Sandbox]
    API -->|Micrometer metrics| Prom[Prometheus]
    Prom --> Grafana[Grafana]
    CI[GitHub Actions] -->|test + build| Image[GHCR image]
    Image --> Runtime[Docker Compose or Kubernetes]
```

The API owns authentication, authorization, transaction classification, expense validation, balance calculation, and settlement planning. PostgreSQL is the source of truth. The React client coordinates server state and keeps review decisions explicit. See [the architecture guide](docs/architecture.md) for request flows, trust boundaries, and deployment detail.

## Local setup

Docker Desktop, Node.js 22+, and Java 21 are required.

```bash
git clone https://github.com/jason3012/got-you-next-time.git && cd got-you-next-time
cp .env.example .env
```

In `.env`, replace the JWT and encryption placeholders with separate random Base64 secrets. To try bank linking, add your Plaid Sandbox client ID and secret and keep `PLAID_ENV=sandbox`.

For an existing local installation, keep the database settings and encryption key from your current `.env`. If you clone into a new folder, use the existing Compose project name with `docker compose -p` to reuse its database volume. Sign in again after the upgrade.

```bash
docker compose up --build -d
npm ci --prefix frontend && npm run frontend:dev
```

Open the client at <http://localhost:5173>, API documentation at <http://localhost:8080/swagger-ui.html> after signing in, and readiness status on the management port at <http://localhost:8081/actuator/health/readiness>.

To try the bank flow with Plaid’s default test data, create a Got You Next Time account, choose **Connect a bank**, and search for First Platypus Bank. Use Plaid’s published Sandbox credentials, then sync and share a posted purchase. [Plaid Sandbox test credentials](https://plaid.com/docs/sandbox/test-credentials/)

## Why this stack

| Choice | Reason |
| --- | --- |
| Java 21 + Spring Boot 3 | Strong transaction boundaries, validation, security primitives, and production diagnostics for the financial core |
| PostgreSQL 16 + Flyway | Relational constraints and repeatable schema evolution suit groups, memberships, splits, and immutable money records |
| React + TypeScript + Vite | Typed component development, fast local feedback, and a small static deployment surface |
| Plaid Sandbox | A realistic account-link and transaction-sync contract without handling bank credentials directly |
| Docker + Kubernetes | One reproducible local stack and a portable path to health-checked, replicated deployment |
| Prometheus + Grafana | Low-friction collection and visualization of request, JVM, and database-pool behavior |

## Decisions worth defending

- **Money uses integer cents.** Arithmetic and persistence stay exact; presentation is the only place decimal currency formatting occurs.
- **Plaid access tokens are encrypted at rest.** A dedicated application key protects provider credentials independently from login-token signing.
- **Webhook processing is idempotent.** Persisted event identity prevents retries from importing the same activity twice.
- **Settlement planning is greedy.** Matching the largest debtors and creditors is fast, deterministic, and easy to explain. It minimizes transfers for common cases without claiming a globally minimal result for every possible balance set.
- **Classification keeps a person in the loop.** Only sufficiently confident transactions become suggestions, and confirmation is required before an expense affects balances. Rejections become negative feedback.

## Measured evidence

Measurements below were collected locally on September 22, 2026. Latency results describe the readiness endpoint on Docker Desktop on Apple Silicon; they are reproducible development evidence, not a production service-level objective.

| Measure | Result | Method |
| --- | ---: | --- |
| Backend test suite | 39 passing | `./mvnw verify` with PostgreSQL 16 Testcontainers |
| Core algorithm coverage | 89.2% lines, 74.7% branches | JaCoCo over classification, splitting, balances, and settlement planning |
| API image size | 263.5 MiB / 276,329,527 bytes | `docker image inspect got-you-next-time-api:latest` |
| Readiness throughput | 1,567 requests/second | 2,000 requests at concurrency 20 |
| Readiness p95 latency | 23 ms | ApacheBench local run, zero failed requests |
| Largest settlement group tested | 1,000 members | Exact-balance unit test producing 500 transfers |

## Verification

Run backend verification with Docker available:

```bash
cd backend
./mvnw verify
```

The HTML coverage report is written to `backend/target/site/jacoco/index.html`.

Run frontend checks from the repository root:

```bash
npm run frontend:lint
npm run frontend:test
npm run frontend:build
```

Rebuild the product tour after updating its source screenshots or title cards:

```bash
./scripts/build-demo-video.sh
```

The script requires FFmpeg and `rsvg-convert` from librsvg.

## Deployment and operations

The production-shaped Docker Compose stack runs the non-root API image against PostgreSQL with health-gated startup. The local Kubernetes overlay adds two API replicas, persistent database storage, ingress, resource limits, metrics-server, horizontal scaling, Prometheus, and a provisioned Grafana dashboard.

Phase 14, the optional AWS/EKS deployment, is intentionally deferred. It can be added later as another deployment target because application configuration, container packaging, health probes, manifests, and observability are already separated from the cloud provider.

The GitHub Actions workflow tests pull requests, publishes the API image to GHCR, and supports an optional cluster deployment when credentials are configured. The root `vercel.json` deploys the frontend; set `VITE_API_URL` to the public HTTPS API before enabling authenticated product flows.

## Reference

- [API reference](docs/api.md)
- [Architecture and security decisions](docs/architecture.md)
- [Kubernetes runbook](docs/kubernetes.md)
- [Settlement algorithm](docs/settlement-algorithm.md)
- [Full build specification](got-you-next-time-build-spec.md)
