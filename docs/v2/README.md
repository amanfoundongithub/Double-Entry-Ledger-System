# Ledger API v2

The v2 API is available under `/api/v2` and runs alongside v1. It has dedicated application packages and separate MongoDB collections for v2 accounts, journal entries, accounting periods, and idempotency records:

- `accounts_v2`
- `journal_entries_v2`
- `accounting_periods_v2`
- `journal_entry_templates_v2`
- `idempotency_records_v2`

## Request headers

All v2 endpoints require `X-Tenant-ID`. Write operations that accept an actor support `X-User-ID`, which defaults to `SYSTEM`.

V2 journal posting, reversal, and template instantiation require `Idempotency-Key`. The key is scoped to the tenant: matching requests replay the stored response, different payloads using the same key are rejected, and concurrent requests using the same key are guarded. Idempotency is not used for every v2 write endpoint.

## Resources

| Resource | Base path | Operations |
| :--- | :--- | :--- |
| Accounts | `/api/v2/accounts` | Create and update; activate/deactivate; list and filter; get by ID or code; retrieve chart tree, audit history, and account ledger |
| Journal entries | `/api/v2/journal-entries` | Post, reverse, list/filter, get by ID or entry number, and query by account or period |
| Accounting periods | `/api/v2/periods` | Create, list/filter, get by code, look up by date, list by fiscal year, start adjustments, close, reopen, and lock |
| Journal templates | `/api/v2/templates` | Create and update; activate/deactivate; list and filter; get by ID or code; manage schedules; instantiate and post |
| Reports | `/api/v2/reports` | Trial balance, income statement, balance sheet, cash-flow statement, and account ledger |

## Improvements in v2

- **Tenant-scoped operations:** account, journal, and period reads and writes are scoped to `X-Tenant-ID`.
- **Isolated persistence:** v2 core records are stored in their own collections instead of reusing v1 account, journal, and period collections.
- **Account controls:** explicit normal-side and cash-flow classifications, cash-equivalent and contra-account validation, account hierarchy, direct-posting controls, activation state, and audit history.
- **Period-aware posting:** journal posting uses v2 period enforcement and tenant-scoped period codes. Periods support adjustment, close, reopen, and lock transitions.
- **Safer journal retries:** tenant-scoped idempotency locks, payload validation, response replay, and lock cleanup after a failed posting.
- **Consistent v2 reporting:** statements and account ledgers use v2 account and journal models.

## Postman collections

Import these collections into Postman. Set `baseUrl` to the running service URL and configure the tenant and sample account/period values as needed.

- [Accounts v2](./accounts-v2.postman_collection.json)
- [Journal v2](./journal-v2.postman_collection.json)
- [Templates v2](./templates-v2.postman_collection.json)
- [Periods v2](./periods-v2.postman_collection.json)
- [Reporting v2](./reporting-v2.postman_collection.json)

Example local base URL: `http://localhost:5555`.
