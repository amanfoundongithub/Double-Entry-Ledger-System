# Summary Of Changes

Use this section to describe the changes you have made in this PR, giving
a brief gist of them, and what is the business justification for the same.

## Reference Issue (If Any) (Recommended)

Paste the issue in this section if you think you have solved, otherwise it
is fine to omit them.

## Changes Done

Document your changes here.

## API and compatibility

- **API version(s) affected:** <!-- v1, v2, both, or N/A -->
- **Breaking or behavior changes:** <!-- None, or describe them -->
- **Persistence or migration impact:** <!-- None, or describe it -->

## Validation Results

- `cd ledger_service && ./gradlew check` — <!-- Passed / Failed / Not run -->
- `cd ledger-core-ui && npm run lint` — <!-- Passed / Failed / Not run -->
- `cd ledger-core-ui && npm test -- --watch=false` — <!-- Passed / Failed / Not run -->
- `cd ledger-core-ui && npm run build` — <!-- Passed / Failed / Not run -->
- Other relevant checks: <!-- command and result, or N/A -->

## Checklist

- [ ] Tests were added or updated where needed.
- [ ] Tests have more than 60% coverage across the repository.
- [ ] Relevant documentation and Postman collections were updated.
- [ ] Backward version compatibility and tenant scoping were considered.
- [ ] No secrets or unrelated changes are included/committed.
