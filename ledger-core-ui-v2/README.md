# LedgerCore UI

The standalone Angular frontend for the LedgerCore v2 API, kept separate from the existing `ledger-core-ui` application.

## Features

- **Sign-in and sessions:** organization + email + password sign-in, forced change of temporary passwords, automatic sign-out when a session ends
- **Role-based UI:** navigation, pages and actions follow the signed-in user's permissions; the API enforces the same rules
- **Ledger:** chart of accounts, balanced journal posting and reversal, accounting-period lifecycle, journal templates, and structured trial balance, income statement, balance sheet, cash-flow and account-ledger reports
- **Administration:** users (invite, edit roles, disable, unlock, reset password), roles and permission matrix, organization profile, security audit trail
- **Platform:** organization onboarding with a first administrator, suspend and activate, and managing a specific organization's users and audit trail
- **Experience:** light and dark themes, animated page transitions, count-up KPIs, skeleton loading, and `prefers-reduced-motion` support

## UI structure

```
src/
├── styles/                  # Design tokens, motion, shared components, layout
└── app/
    ├── core/                # Auth, API services, interceptor, guards, models
    ├── layout/              # Application shell (sidebar, top bar)
    ├── shared/              # Icon, modal, count-up and permission directives
    └── features/            # auth, dashboard, accounts, journal, periods,
                             # templates, reports, admin/*, platform/*
```

Every page is a lazily loaded standalone component. Routes declare the permissions they need through `permissionGuard`; templates hide controls with `*appCan="'PERMISSION'"`.

The access token is stored in `localStorage` and sent as a bearer token to `/api/v2`. The tenant comes from the token, so the UI sends no `X-Tenant-ID` or `X-User-ID` headers, except when a platform operator manages another organization.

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

Open `http://localhost:4210`. The development proxy forwards `/api` requests to the backend.

On a fresh database the backend creates a platform administrator in the `platform` organization (`admin@ledger.local`; set `LEDGER_BOOTSTRAP_ADMIN_PASSWORD` or read the temporary password from the backend log). Sign in as that user to create organizations and their administrators.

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
