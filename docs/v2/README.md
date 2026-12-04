# Ledger API v2

The v2 API is available under `/api/v2` and runs alongside v1. It has dedicated application packages and separate MongoDB collections for v2 accounts, journal entries, accounting periods, and idempotency records:

- `accounts_v2`
- `journal_entries_v2`
- `accounting_periods_v2`
- `journal_entry_templates_v2`
- `idempotency_records_v2`
- `tenants_v2`
- `users_v2`
- `security_audit_v2`

## Authentication and request headers

Every `/api/v2` endpoint except `POST /api/v2/auth/login` requires `Authorization: Bearer <accessToken>`. Sign in with an organization ID, email and password; the response contains the token, its expiry and the caller's roles and permissions.

- `X-Tenant-ID` is optional for ordinary users: the tenant always comes from the token, and a different value is rejected with `403`. Platform operators (role `PLATFORM_ADMIN`) may send another organization's ID to manage its users.
- `X-User-ID` is ignored. The audit actor is always the authenticated user's email.
- V2 journal posting, reversal, and template instantiation require `Idempotency-Key`. The key is scoped to the tenant: matching requests replay the stored response, different payloads using the same key are rejected, and concurrent requests using the same key are guarded. Idempotency is not used for every v2 write endpoint.

Errors are RFC 9457 problem details; identity failures add a `code` (for example `PASSWORD_CHANGE_REQUIRED`, `ACCOUNT_LOCKED`, `TENANT_SUSPENDED`) that clients can branch on.

### Roles and permissions

Each endpoint requires one or more permissions; roles are fixed sets of permissions and a user may hold several. Endpoints without a declared policy are denied.

| Permission | Platform admin | Org admin | Controller | Accountant | Auditor | Viewer |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| `ACCOUNT_READ` | | ✓ | ✓ | ✓ | ✓ | ✓ |
| `ACCOUNT_WRITE` | | ✓ | ✓ | ✓ | | |
| `JOURNAL_READ` | | ✓ | ✓ | ✓ | ✓ | ✓ |
| `JOURNAL_POST` | | ✓ | ✓ | ✓ | | |
| `JOURNAL_REVERSE` | | ✓ | ✓ | | | |
| `PERIOD_READ` | | ✓ | ✓ | ✓ | ✓ | ✓ |
| `PERIOD_MANAGE` (create, adjust, close) | | ✓ | ✓ | | | |
| `PERIOD_REOPEN` (reopen, lock) | | ✓ | ✓ | | | |
| `TEMPLATE_READ` | | ✓ | ✓ | ✓ | ✓ | ✓ |
| `TEMPLATE_WRITE` | | ✓ | ✓ | | | |
| `TEMPLATE_POST` (instantiate, advance) | | ✓ | ✓ | ✓ | | |
| `REPORT_READ` | | ✓ | ✓ | ✓ | ✓ | ✓ |
| `USER_READ` | ✓ | ✓ | | | ✓ | |
| `USER_MANAGE` | ✓ | ✓ | | | | |
| `AUDIT_READ` (security and account audit trails) | ✓ | ✓ | ✓ | | ✓ | |
| `TENANT_UPDATE` | | ✓ | | | | |
| `TENANT_MANAGE` | ✓ | | | | | |

Rules enforced when managing users:

- Platform roles exist only in the `platform` organization, and organization roles only in other organizations.
- Organization administrators can grant a role only if they hold all of its permissions; platform operators can grant any organization role.
- Every organization keeps at least one active administrator, and users cannot disable themselves.
- Temporary passwords (generated at creation or reset) must be replaced at first sign-in; until then only `/auth/me` and `/auth/change-password` are available.
- Five consecutive failed sign-ins lock the account for 15 minutes; an administrator can unlock it.
- Changing a password or disabling a user revokes their existing tokens. Role changes apply immediately because permissions are read from the user record on every request.

### First start

On first start the service creates the `platform` organization and a platform administrator (`LEDGER_BOOTSTRAP_ADMIN_EMAIL`, default `admin@ledger.local`). Set `LEDGER_BOOTSTRAP_ADMIN_PASSWORD` to choose its password; otherwise a temporary one is logged once. Set `LEDGER_JWT_SECRET` (at least 32 characters) so tokens survive restarts and work across instances.

Tenant IDs that already own v2 accounts are registered as organizations automatically at startup. They have no users yet: sign in as the platform administrator and create an administrator through `POST /api/v2/users` with `X-Tenant-ID` set to that organization.

## Resources

| Resource | Base path | Operations |
| :--- | :--- | :--- |
| Authentication | `/api/v2/auth` | Login, refresh token, current session, change password |
| Organizations | `/api/v2/tenants` | Create with first administrator, list, get, update, suspend, activate (platform); get and update the current organization |
| Users and roles | `/api/v2/users`, `/api/v2/roles` | Create, list/search, get, update, replace roles, disable/enable, unlock, reset password; role and permission catalog |
| Security audit | `/api/v2/audit-logs` | Sign-ins, lockouts, role changes, denials, and organization and user changes |
| Accounts | `/api/v2/accounts` | Create and update; activate/deactivate; list and filter; get by ID or code; retrieve chart tree, audit history, and account ledger |
| Journal entries | `/api/v2/journal-entries` | Post, reverse, list/filter, get by ID or entry number, and query by account or period |
| Accounting periods | `/api/v2/periods` | Create, list/filter, get by code, look up by date, list by fiscal year, start adjustments, close, reopen, and lock |
| Journal templates | `/api/v2/templates` | Create and update; activate/deactivate; list and filter; get by ID or code; manage schedules; instantiate and post |
| Reports | `/api/v2/reports` | Trial balance, income statement, balance sheet, cash-flow statement, and account ledger |

## Improvements in v2

- **Tenant-scoped operations:** account, journal, and period reads and writes are scoped to the caller's organization.
- **Organizations, users and RBAC:** token-based sign-in, organization and user management, six built-in roles mapped to endpoint permissions, account lockout, and a security audit trail.
- **Isolated persistence:** v2 core records are stored in their own collections instead of reusing v1 account, journal, and period collections.
- **Account controls:** explicit normal-side and cash-flow classifications, cash-equivalent and contra-account validation, account hierarchy, direct-posting controls, activation state, and audit history.
- **Period-aware posting:** journal posting uses v2 period enforcement and tenant-scoped period codes. Periods support adjustment, close, reopen, and lock transitions.
- **Safer journal retries:** tenant-scoped idempotency locks, payload validation, response replay, and lock cleanup after a failed posting.
- **Consistent v2 reporting:** statements and account ledgers use v2 account and journal models.

## Postman collections

Import these collections into Postman. Set `baseUrl` to the running service URL and configure the tenant and sample account/period values as needed.

- [Identity & access v2](./identity-v2.postman_collection.json): run Login first; its token is shared by all collections through the `accessToken` variable
- [Accounts v2](./accounts-v2.postman_collection.json)
- [Journal v2](./journal-v2.postman_collection.json)
- [Templates v2](./templates-v2.postman_collection.json)
- [Periods v2](./periods-v2.postman_collection.json)
- [Reporting v2](./reporting-v2.postman_collection.json)

Example local base URL: `http://localhost:5555`.
