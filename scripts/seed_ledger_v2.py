from __future__ import annotations

import argparse
import json
import os
import sys
import uuid
from typing import Any
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

DEFAULT_BASE_URL = "http://localhost:5555/api/v2"
DEFAULT_TENANT_ID = "ledger-v2-demo"
SEED_NAMESPACE = uuid.UUID("cb6f0ed4-48b4-4d54-a182-995ad8cc534f")
ACCESS_TOKENS: dict[str, str] = {}
PERIOD_CODE = "2026-12"

ACCOUNT_SPECS: tuple[dict[str, Any], ...] = (
    {
        "code": "V2D-100",
        "name": "Demo Operating Cash",
        "type": "ASSET",
        "normalSide": "DEBIT",
        "cashFlowCategory": "OPERATING",
        "cashEquivalent": True,
        "contra": False,
        "systemAccount": False,
        "currency": "INR",
        "allowDirectPosting": True,
        "reason": "Created by the v2 demo seed script",
        "description": "Cash account for the v2 demo ledger",
    },
    {
        "code": "V2D-300",
        "name": "Demo Owner Capital",
        "type": "EQUITY",
        "normalSide": "CREDIT",
        "cashFlowCategory": "FINANCING",
        "cashEquivalent": False,
        "contra": False,
        "systemAccount": False,
        "currency": "INR",
        "allowDirectPosting": True,
        "reason": "Created by the v2 demo seed script",
        "description": "Equity funding for the v2 demo ledger",
    },
    {
        "code": "V2D-400",
        "name": "Demo Service Revenue",
        "type": "REVENUE",
        "normalSide": "CREDIT",
        "cashFlowCategory": "NONE",
        "cashEquivalent": False,
        "contra": False,
        "systemAccount": False,
        "currency": "INR",
        "allowDirectPosting": True,
        "reason": "Created by the v2 demo seed script",
        "description": "Service revenue for the v2 demo ledger",
    },
    {
        "code": "V2D-500",
        "name": "Demo Operating Expense",
        "type": "EXPENSE",
        "normalSide": "DEBIT",
        "cashFlowCategory": "NONE",
        "cashEquivalent": False,
        "contra": False,
        "systemAccount": False,
        "currency": "INR",
        "allowDirectPosting": True,
        "reason": "Created by the v2 demo seed script",
        "description": "Operating expenses for the v2 demo ledger",
    },
)

PERIOD_SPEC: dict[str, Any] = {
    "periodCode": PERIOD_CODE,
    "name": "December 2026 — V2 Demo",
    "fiscalYear": 2026,
    "periodNumber": 12,
    "startDate": "2026-12-01T00:00:00Z",
    "endDate": "2027-01-01T00:00:00Z",
}

TEMPLATE_CODE = "V2D-EXPENSE"
TEMPLATE_SPEC: dict[str, Any] = {
    "code": TEMPLATE_CODE,
    "name": "Demo operating expense",
    "description": "A fixed-value example template for the v2 demo tenant.",
    "defaultDescription": "Demo operating expense",
    "referencePrefix": "V2D",
    "currency": "INR",
    "category": "EXPENSE",
    "lines": [
        {
            "lineNumber": 1,
            "accountCode": "V2D-500",
            "accountName": "Demo Operating Expense",
            "accountType": "EXPENSE",
            "side": "DEBIT",
            "cashFlowCategory": "NONE",
            "defaultMemo": "Demo expense allocation",
            "allocationType": "FIXED",
            "fixedAmount": 2500,
            "percentValue": None,
            "balancingLeg": False,
            "metadata": {},
        },
        {
            "lineNumber": 2,
            "accountCode": "V2D-100",
            "accountName": "Demo Operating Cash",
            "accountType": "ASSET",
            "side": "CREDIT",
            "cashFlowCategory": "OPERATING",
            "defaultMemo": "Paid from demo cash",
            "allocationType": "FIXED",
            "fixedAmount": 2500,
            "percentValue": None,
            "balancingLeg": False,
            "metadata": {},
        },
    ],
}

JOURNAL_SPECS: tuple[dict[str, Any], ...] = (
    {
        "key": "opening-capital",
        "reference": "V2D-CAPITAL",
        "description": "Demo opening capital contribution",
        "postingDate": "2026-12-01T09:00:00Z",
        "lines": [
            {"accountCode": "V2D-100", "debitAmount": 100000, "creditAmount": 0, "memo": "Opening bank funding"},
            {"accountCode": "V2D-300", "debitAmount": 0, "creditAmount": 100000, "memo": "Owner contribution"},
        ],
    },
    {
        "key": "service-revenue",
        "reference": "V2D-REV-001",
        "description": "Demo consulting services received in cash",
        "postingDate": "2026-12-02T10:00:00Z",
        "lines": [
            {"accountCode": "V2D-100", "debitAmount": 25000, "creditAmount": 0, "memo": "Client payment"},
            {"accountCode": "V2D-400", "debitAmount": 0, "creditAmount": 25000, "memo": "Consulting revenue"},
        ],
    },
    {
        "key": "operating-expense",
        "reference": "V2D-EXP-001",
        "description": "Demo operating expense paid in cash",
        "postingDate": "2026-12-03T11:00:00Z",
        "lines": [
            {"accountCode": "V2D-500", "debitAmount": 5000, "creditAmount": 0, "memo": "Workspace expense"},
            {"accountCode": "V2D-100", "debitAmount": 0, "creditAmount": 5000, "memo": "Cash payment"},
        ],
    },
)


def idempotency_key(tenant_id: str, operation: str) -> str:
    return str(uuid.uuid5(SEED_NAMESPACE, f"{tenant_id}:{operation}"))


def request_headers(tenant_id: str, *, idempotency: str | None = None) -> dict[str, str]:
    headers = {
        "X-Tenant-ID": tenant_id,
        "X-Correlation-Id": str(uuid.uuid4()),
    }
    token = ACCESS_TOKENS.get(tenant_id)
    if token:
        headers["Authorization"] = f"Bearer {token}"
    if idempotency:
        headers["Idempotency-Key"] = idempotency
    return headers


def login(base_url: str, tenant_id: str, email: str, password: str) -> None:
    session = request_json(
        base_url,
        "/auth/login",
        "POST",
        tenant_id,
        payload={"tenantId": tenant_id, "email": email, "password": password},
    )
    if session.get("session", {}).get("user", {}).get("mustChangePassword"):
        raise RuntimeError(
            f"{email} must change its temporary password first (sign in to the UI or call /auth/change-password)"
        )
    ACCESS_TOKENS[tenant_id] = session["accessToken"]
    print(f"Signed in as {email} to organization {tenant_id!r}")


def request_json(
    base_url: str,
    path: str,
    method: str,
    tenant_id: str,
    *,
    payload: dict[str, Any] | None = None,
    idempotency: str | None = None,
    params: dict[str, str] | None = None,
) -> dict[str, Any]:
    url = f"{base_url.rstrip('/')}/{path.lstrip('/')}"
    if params:
        url = f"{url}?{ '&'.join(f'{key}={value}' for key, value in params.items())}"
    headers = request_headers(tenant_id, idempotency=idempotency)
    data = None
    if payload is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(payload).encode("utf-8")

    request = Request(url, data=data, headers=headers, method=method)
    try:
        with urlopen(request, timeout=20.0) as response:
            response_body = response.read()
    except HTTPError as error:
        detail = error.read().decode("utf-8", errors="replace")
        raise RuntimeError(f"{method} {path} failed ({error.code}): {detail}") from error
    except URLError as error:
        raise RuntimeError(f"{method} {path} could not reach the API: {error.reason}") from error

    if not response_body:
        return {}
    body = json.loads(response_body)
    if not isinstance(body, dict):
        raise RuntimeError(f"{method} {path} returned an unexpected JSON response")
    return body


def get_page(base_url: str, path: str, tenant_id: str) -> list[dict[str, Any]]:
    body = request_json(
        base_url,
        path,
        "GET",
        tenant_id,
        params={"page": "0", "size": "200"},
    )
    content = body.get("content")
    if not isinstance(content, list):
        raise RuntimeError(f"GET {path} returned an unexpected page response")
    return content


def create_if_missing(
    base_url: str,
    path: str,
    payload: dict[str, Any],
    existing: list[dict[str, Any]],
    match_field: str,
    tenant_id: str,
) -> dict[str, Any]:
    value = payload[match_field]
    found = next((item for item in existing if item.get(match_field) == value), None)
    if found:
        print(f"Already present: {match_field}={value}")
        return found

    created = request_json(base_url, path, "POST", tenant_id, payload=payload)
    print(f"Created: {match_field}={value}")
    return created


def ensure_period(base_url: str, tenant_id: str) -> None:
    periods = get_page(base_url, "/periods", tenant_id)
    existing = next((period for period in periods if period.get("periodCode") == PERIOD_CODE), None)
    if existing:
        print(f"Already present: periodCode={PERIOD_CODE}")
        return

    request_json(
        base_url,
        "/periods",
        "POST",
        tenant_id,
        payload=PERIOD_SPEC,
    )
    print(f"Created: periodCode={PERIOD_CODE}")


def ensure_template(base_url: str, tenant_id: str) -> None:
    templates = get_page(base_url, "/templates", tenant_id)
    existing = next((template for template in templates if template.get("code") == TEMPLATE_CODE), None)
    if existing:
        print(f"Already present: template code={TEMPLATE_CODE}")
        return

    request_json(
        base_url,
        "/templates",
        "POST",
        tenant_id,
        payload=TEMPLATE_SPEC,
    )
    print(f"Created: template code={TEMPLATE_CODE}")


def post_journal_entries(base_url: str, tenant_id: str) -> None:
    for spec in JOURNAL_SPECS:
        operation = spec["key"]
        payload = {
            "reference": spec["reference"],
            "sourceType": "SEED_SCRIPT_V2",
            "entryType": "STANDARD",
            "postingDate": spec["postingDate"],
            "transactionDate": spec["postingDate"],
            "description": spec["description"],
            "periodId": PERIOD_CODE,
            "currency": "INR",
            "lines": spec["lines"],
            "metadata": {"seed": "ledger-v2-demo"},
        }
        entry = request_json(
            base_url,
            "/journal-entries",
            "POST",
            tenant_id,
            payload=payload,
            idempotency=idempotency_key(tenant_id, f"journal:{operation}"),
        )
        print(f"Posted: journal entry {entry.get('entryNumber', entry.get('id', operation))}")


def instantiate_template(base_url: str, tenant_id: str) -> None:
    entry = request_json(
        base_url,
        f"/templates/{TEMPLATE_CODE}/instantiate",
        "POST",
        tenant_id,
        payload={
            "reference": "V2D-TPL-001",
            "periodId": PERIOD_CODE,
            "postingDate": "2026-12-04T09:00:00Z",
        },
        idempotency=idempotency_key(tenant_id, "template:instantiate-expense"),
    )
    print(f"Posted: template entry {entry.get('entryNumber', entry.get('id', TEMPLATE_CODE))}")


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Seed demo data through the Ledger Service v2 HTTP API."
    )
    parser.add_argument(
        "--base-url",
        default=os.getenv("LEDGER_V2_API_URL", DEFAULT_BASE_URL),
        help="V2 API base URL (default: %(default)s)",
    )
    parser.add_argument(
        "--tenant-id",
        action="append",
        default=None,
        help="Tenant ID to seed; repeat the option or provide comma-separated IDs. Required with --apply.",
    )
    parser.add_argument(
        "--email",
        default=os.getenv("LEDGER_V2_EMAIL"),
        help="Login email of an organization administrator (or LEDGER_V2_EMAIL). Required with --apply.",
    )
    parser.add_argument(
        "--password",
        default=os.getenv("LEDGER_V2_PASSWORD"),
        help="Login password (prefer the LEDGER_V2_PASSWORD environment variable). Required with --apply.",
    )
    parser.add_argument(
        "--apply",
        action="store_true",
        help="Write seed data. Without this flag the script only prints its plan.",
    )
    return parser.parse_args()


def print_plan(base_url: str, tenant_ids: list[str]) -> None:
    print(f"Dry run for {len(tenant_ids)} tenant(s) using API {base_url}")
    for tenant_id in tenant_ids:
        print(
            f"- {tenant_id}: ensure {len(ACCOUNT_SPECS)} accounts, period {PERIOD_CODE}, "
            f"template {TEMPLATE_CODE}; post {len(JOURNAL_SPECS)} balanced entries "
            "and instantiate the template."
        )
    print("No HTTP requests were made. Add --apply (with --email and --password of an organization administrator) to write to the selected API.")


def seed(base_url: str, tenant_id: str) -> None:
    existing_accounts = get_page(base_url, "/accounts", tenant_id)
    accounts_by_code: dict[str, dict[str, Any]] = {
        account["code"]: account for account in existing_accounts if "code" in account
    }

    for account_spec in ACCOUNT_SPECS:
        account = create_if_missing(
            base_url,
            "/accounts",
            account_spec,
            list(accounts_by_code.values()),
            "code",
            tenant_id,
        )
        accounts_by_code[account_spec["code"]] = account

    ensure_period(base_url, tenant_id)
    ensure_template(base_url, tenant_id)
    post_journal_entries(base_url, tenant_id)
    instantiate_template(base_url, tenant_id)

    print(f"V2 demo seed completed for tenant {tenant_id!r}.")


def main() -> int:
    args = parse_args()
    base_url = args.base_url.rstrip("/")
    if not base_url.endswith("/api/v2"):
        print("Error: --base-url must point to the /api/v2 endpoint.", file=sys.stderr)
        return 2

    requested_tenants = args.tenant_id or (
        [os.environ["LEDGER_V2_TENANT_ID"]] if os.getenv("LEDGER_V2_TENANT_ID") else []
    )
    tenant_ids = list(
        dict.fromkeys(
            tenant_id.strip()
            for value in requested_tenants
            for tenant_id in value.split(",")
            if tenant_id.strip()
        )
    )
    if not args.apply:
        print_plan(base_url, tenant_ids or [DEFAULT_TENANT_ID])
        return 0
    if not tenant_ids:
        print(
            "Error: pass --tenant-id or set LEDGER_V2_TENANT_ID when using --apply.",
            file=sys.stderr,
        )
        return 2

    if not args.email or not args.password:
        print(
            "Error: pass --email and --password (or set LEDGER_V2_EMAIL and LEDGER_V2_PASSWORD) when using --apply.",
            file=sys.stderr,
        )
        return 2

    for tenant_id in tenant_ids:
        try:
            login(base_url, tenant_id, args.email, args.password)
            seed(base_url, tenant_id)
        except (KeyError, RuntimeError, OSError) as error:
            print(f"Seed stopped for tenant {tenant_id!r}: {error}", file=sys.stderr)
            return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
