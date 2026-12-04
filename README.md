# LedgerCore

[![Service CI](https://github.com/amanfoundongithub/Double-Entry-Ledger/actions/workflows/service-ci.yml/badge.svg?branch=main)](https://github.com/amanfoundongithub/Double-Entry-Ledger/actions/workflows/service-ci.yml)
[![Angular CI](https://github.com/amanfoundongithub/Double-Entry-Ledger/actions/workflows/angular-ci.yml/badge.svg?branch=main)](https://github.com/amanfoundongithub/Double-Entry-Ledger/actions/workflows/angular-ci.yml)
[![Container Images](https://github.com/amanfoundongithub/Double-Entry-Ledger/actions/workflows/docker-publish.yml/badge.svg?branch=main)](https://github.com/amanfoundongithub/Double-Entry-Ledger/actions/workflows/docker-publish.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](./LICENSE)

LedgerCore is an accrual-based, double-entry general ledger. A Spring Boot REST API manages accounts, journals, periods, reusable templates, schedules, and financial reports; an Angular application provides the working UI. MongoDB is the persistence layer.

## Features

- **Chart of accounts:** account codes and names, normal debit/credit sides, cash-flow categories, contra accounts, parent accounts, currencies, and account activation/deactivation.
- **Journal entries:** balanced debit/credit posting, entry and entry-number lookup, recent-entry browsing, account filtering, and reversal with audit fields.
- **Accounting periods:** create periods and transition them through open, closed, locked, and reopened states.
- **Account ledgers:** retrieve dated debit, credit, and running-balance activity for an account.
- **Financial reports:** trial balance, income statement, balance sheet, and cash-flow statement.
- **Journal templates:** create, clone, delete, and post system or custom templates with fixed, percentage, or balancing allocation lines.
- **Recurring schedules:** weekly, monthly, quarterly, or yearly template schedules with configurable intervals and next-run dates.
- **Reliability:** idempotency keys, correlation-ID tracing, domain exceptions, and an outbox event relay.
- **Runtime:** Java virtual threads are enabled for the Spring application.

## Architecture

```mermaid
flowchart LR
    Browser --> UI["Angular UI"]
    UI -->|"/api/v1 and /api/v2"| API["Spring Boot API"]
    API --> V1["V1 modules"]
    API --> V2["V2 modules"]
    V1 --> MongoDB[(MongoDB)]
    V2 --> MongoDB
```

The UI routes API requests through its development proxy or the production nginx proxy. V1 and v2 run side by side in the same backend and maintain version-specific modules and persistence.

## Technology

| Area | Current implementation |
| :--- | :--- |
| Backend | Java 25, Spring Boot 4.2.0, Spring MVC, Spring Data MongoDB, Jakarta Validation, Gradle |
| Frontend | Angular 21.2, Angular CLI 21.2.30, TypeScript 5.9, RxJS 7.8 |
| Testing | Angular Vitest/ESLint and Spring/JUnit/Gradle |
| Database | MongoDB |
| Local startup | `dev.sh` |
| Containers and CI | Docker, GitHub Actions, GitHub Container Registry |

## Project layout

```text
.
├── ledger-core-ui/
│   ├── src/app/features/  # Accounts, ledger, journal, periods, statements, templates
│   ├── nginx/             # Production API proxy template
│   └── Dockerfile
├── ledger-core-ui-v2/     # Separate Angular UI for the tenant-scoped API
└── ledger_service/
    ├── src/main/java/com/ledger_core/ledger_core/
    │   ├── shared/         # Cross-version infrastructure and domain support
    │   ├── v1/             # V1 accounts, journal, periods, reporting, templates, idempotency
    │   ├── v2/             # V2 accounts, journal, periods, reporting, templates, idempotency
    │   └── outbox/         # Shared event outbox
    └── Dockerfile
```

## Prerequisites

- Java 25
- Node.js 22
- npm 11
- MongoDB

The repository includes the Gradle wrapper.

## Configuration

The backend is configured with the `local` Spring profile by default and reads:

```text
MONGODB_URI
MONGODB_AUTO_INDEX_CREATION
```

Example local setup:

```bash
export MONGODB_URI='mongodb://localhost:27017/ledger'
export MONGODB_AUTO_INDEX_CREATION=true
```

Keep database credentials outside source control and use environment variables or a secret manager for deployments.

## Run both applications

From the repository root:

```bash
./dev.sh
```

- Backend: `http://localhost:5555`
- Frontend: `http://localhost:4200`

The script starts both processes, and stopping or failing either process stops the remaining process.

## Run separately

### Backend

```bash
cd ledger_service
./gradlew bootRun
```

Actuator endpoints are exposed at `/actuator/health` and `/actuator/info`.

### Frontend

```bash
cd ledger-core-ui
npm ci
npm start
```

The Angular dev server proxies `/api` to `http://localhost:5555`.

### Separate UI for the tenant-scoped API

```bash
cd ledger-core-ui-v2
npm ci
npm start
```

This UI runs at `http://localhost:4210` and proxies `/api` to the same backend. Sign in with an organization ID, email and password. On first start the backend creates the `platform` organization and an administrator (`admin@ledger.local`); set `LEDGER_BOOTSTRAP_ADMIN_PASSWORD` to choose its password, or read the temporary one from the backend log. See the [API v2 guide](./docs/v2/README.md) for roles and permissions.

## Run with Docker Compose

Build and start MongoDB, the backend, and the UI:

```bash
docker compose up --build
```

- UI: `http://localhost:8080`
- Separate UI: `http://localhost:8081`
- Backend: `http://localhost:5555`
- MongoDB data is stored in the `mongo-data` volume and its port is bound to localhost.

To customize the published host ports, copy `.env.example` to `.env` and edit the port values. Stop the services with `docker compose down`; this keeps the database volume.

## UI routes

| Route | Page |
| :--- | :--- |
| `/journal` | Journal entry composer, recent entries, reversals, and sample scenarios |
| `/accounts` | Chart-of-account management |
| `/accounts/:accountId/ledger` | Dated account ledger |
| `/periods` | Create, close, lock, and reopen periods |
| `/statements` | Trial balance, income statement, balance sheet, and cash flow |
| `/templates` | Browse, clone, create, delete, schedule, and post journal templates |

The root route redirects to `/journal`.

## API versions

The backend exposes the existing API at `/api/v1` and the newer, independently versioned API at `/api/v2`. Both versions can run side by side.

- [API v1 guide](./docs/v1/README.md): existing accounts, journal, periods, reports, and templates API.
- [API v2 guide](./docs/v2/README.md): organizations, users and role-based access, tenant-scoped APIs, v2 improvements, routes, headers, and Postman examples.

Both versions support journal posting and reversal with `Idempotency-Key`. V2 scopes these keys to the tenant and uses separate persistence collections for its accounts, journals, periods, templates, and idempotency data. Requests may include `X-Correlation-Id` for tracing.

## Validation

Frontend:

```bash
cd ledger-core-ui
npm ci
npm run lint
npm test -- --watch=false
npm run build
```

Separate frontend:

```bash
cd ledger-core-ui-v2
npm ci
npm run check
```

Backend:

```bash
cd ledger_service
./gradlew check
```

The CI workflows run these checks on pushes and pull requests targeting `main`, and also verify the container builds.

## Project policies

- [Contributing](./CONTRIBUTING.md)
- [Support](./SUPPORT.md)
- [Code of Conduct](./CODE_OF_CONDUCT.md)
- [Security Policy](./SECURITY.md)
- [Changelog](./CHANGELOG.md)
- [License](./LICENSE)
- [Manual release workflow](./.github/workflows/release.yml)

## Container images

Published images:

- `ghcr.io/<owner>/ledger-core-ui`
- `ghcr.io/<owner>/ledger-core-ui-v2`
- `ghcr.io/<owner>/ledger-service`

The service image runs as an unprivileged user and requires `MONGODB_URI` and `MONGODB_AUTO_INDEX_CREATION`. The UI image serves the Angular build with nginx and proxies `/api/` to `http://ledger-service:5555` by default. Override the upstream with `API_UPSTREAM`.

Example:

```bash
docker network create ledger

docker run -d --name ledger-service --network ledger -p 5555:5555 \
  -e MONGODB_URI='mongodb://mongodb:27017/ledger' \
  -e MONGODB_AUTO_INDEX_CREATION=true \
  ghcr.io/<owner>/ledger-service:latest

docker run -d --name ledger-ui --network ledger -p 8080:8080 \
  ghcr.io/<owner>/ledger-core-ui:latest

docker run -d --name ledger-ui-v2 --network ledger -p 8081:8080 \
  ghcr.io/<owner>/ledger-core-ui-v2:latest
```

Open `http://localhost:8080` for the existing UI or `http://localhost:8081` for the separate UI.
