# LedgerCore UI

The standalone Angular frontend for the LedgerCore API, kept separate from the existing `ledger-core-ui` application.

## Features

- Tenant-scoped account listing and account creation
- Balanced journal posting, recent entries, and reversals
- Accounting-period creation and lifecycle actions
- Trial balance, income statement, balance sheet, cash-flow, and account-ledger reports
- Tenant-scoped template browsing and instantiate-and-post
- Persistent tenant selection; requests to `/api/v2` include `X-Tenant-ID` and mutation requests include `X-User-ID`

## UI structure

The workbench provides navigation and tenant selection. Each area is implemented as an independent standalone component under `src/app/features/`: accounts, journal, periods, reports, and templates. Shared layout and responsive feature styles live in `src/app/app.scss` and `src/app/features/workbench/workbench-styles.scss`.

## Development

Prerequisites:

- Node.js 22
- npm 11
- LedgerCore backend at `http://localhost:5555`

Install dependencies and start this UI:

```bash
npm ci
npm start
```

Open `http://localhost:4210`. The development proxy forwards `/api` requests to the backend. The initial tenant ID is `demo`; change it in the UI to use another tenant. The selection is stored in this browser.

## Commands

```bash
npm start                 # Development server with API proxy
npm run lint              # Lint TypeScript and Angular templates
npm test -- --watch=false # Run unit tests once
npm run build             # Create the production bundle
npm run check             # Run lint, tests, and production build
```

The production bundle is written to `dist/ledger-core-ui-v2/browser`.

## Production container

```bash
docker build -t ledger-core-ui-v2 .
docker run --rm -p 8081:8080 \
  -e API_UPSTREAM=http://ledger-service:5555 \
  ledger-core-ui-v2
```

Open `http://localhost:8081`.
