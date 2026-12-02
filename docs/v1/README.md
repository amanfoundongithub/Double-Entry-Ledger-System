# Ledger API v1

The existing Ledger API is available under `/api/v1`. The v1 endpoints remain available alongside the independently versioned v2 API.

## Resources

| Resource | Base path | Operations |
| :--- | :--- | :--- |
| Accounts | `/api/v1/accounts` | Create, list and filter, get by ID or code, deactivate, and retrieve an account ledger |
| Journal entries | `/api/v1/journal-entries` | Post, list by account, list recent entries, get by ID or entry number, and reverse |
| Accounting periods | `/api/v1/periods` | Create, list, get by ID, close, lock, and reopen |
| Reports | `/api/v1/reports` | Trial balance, income statement, balance sheet, and cash-flow statement |
| Templates | `/api/v1/templates` | List, get, create, delete, and advance a recurring schedule |

## Journal and template routes

```text
GET    /api/v1/journal-entries?accountId={id}
GET    /api/v1/journal-entries/recent?limit={1-100}
GET    /api/v1/journal-entries/{id}
GET    /api/v1/journal-entries/number/{entryNumber}
POST   /api/v1/journal-entries
POST   /api/v1/journal-entries/{id}/reverse

GET    /api/v1/templates
GET    /api/v1/templates/{id}
POST   /api/v1/templates
DELETE /api/v1/templates/{id}
POST   /api/v1/templates/{id}/advance-schedule
```

Journal posting and reversal require an `Idempotency-Key` header. A repeated key with the same request payload replays the stored response; reusing the key with a different payload is rejected.

Template schedules support `NONE`, `WEEKLY`, `MONTHLY`, `QUARTERLY`, and `YEARLY`, a positive interval, a next-run date, and automatic date advancement after posting.

## Requests and tracing

Use the API base URL of the running service, for example `http://localhost:5555`. Requests may include `X-Correlation-Id` for tracing.

## Postman collection

Import [Ledger API v1](./ledger-v1.postman_collection.json) to exercise account, journal, period, report, and template endpoints. Create the test accounts and an open period before posting a journal entry. Configure the sample dates to avoid overlapping existing periods. Period locking and account deactivation affect state; run those requests only when intended.
