# Changelog

Notable project changes are recorded here. Entries are grouped by release and by change type.

## [Unreleased]

### Added

- v2 organizations (tenants), users and role-based access control: bearer-token sign-in, six built-in roles with per-endpoint permissions, account lockout, forced password change for temporary passwords, and a security audit trail (`/api/v2/auth`, `/tenants`, `/users`, `/roles`, `/audit-logs`).
- Identity & access Postman collection; all v2 collections now send a bearer token.

### Changed

- **Breaking:** every `/api/v2` endpoint except login now requires `Authorization: Bearer`. The tenant is taken from the token, `X-User-ID` is ignored, and the audit actor is the signed-in user's email. `scripts/seed_ledger_v2.py` takes `--email` and `--password`.
- Viewing an account's audit history now also requires `AUDIT_READ`.

### Fixed

### Removed

