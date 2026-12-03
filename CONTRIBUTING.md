# Contributing

Thanks for your interest in improving LedgerCore. Contributions of bug fixes, tests, documentation, and features are welcome.

## Before you start

- Check existing issues and pull requests to avoid duplicating work.
- For larger changes, open an issue first to discuss the proposed approach.
- Keep changes focused and preserve the behavior of existing API versions unless a change is intentional and documented.

## Development setup

Install the prerequisites listed in the [README](./README.md): Java 25, Node.js 22, npm 11, and MongoDB. Configure `MONGODB_URI` and `MONGODB_AUTO_INDEX_CREATION` as described there.

Run the backend from the repository root:

```bash
cd ledger_service
./gradlew bootRun
```

Run the frontend from the repository root:

```bash
cd ledger-core-ui
npm ci
npm start
```

## Validate changes

Run the checks relevant to your change before opening a pull request.

Backend:

```bash
cd ledger_service
./gradlew check
```

Frontend:

```bash
cd ledger-core-ui
npm ci
npm run lint
npm test -- --watch=false
npm run build
```

Include each command you ran and its result in the pull request. If a relevant check could not be run, explain why.

## Release process

Maintainers create releases manually from the `main` branch using the [Manual Release workflow](./.github/workflows/release.yml). Provide a semantic version such as `1.2.3`; prerelease versions such as `1.2.3-rc.1` require the prerelease option. The workflow runs backend and frontend checks, creates a GitHub Release and `v`-prefixed tag, then publishes versioned `ledger-service` and `ledger-core-ui` images to GitHub Container Registry.

## Pull requests

- Describe the problem and the intended change.
- Include focused tests for new or changed behavior.
- Update documentation and Postman collections when API behavior changes.
- State which API version is affected, and call out compatibility or persistence changes.
- Do not include credentials, secrets, generated build output, or unrelated formatting changes.

