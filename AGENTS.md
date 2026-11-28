# AGENTS.md

Instructions for coding agents working in this repository.

## Working style
- Be direct. Skip padded intros, restating the request, and line-by-line code recaps.
- Inspect existing code before editing. Prefer targeted fixes over broad rewrites.
- State what changed, why, tests run, and unresolved issues.

## Code organization
- Prefer cohesive, single-responsibility modules with clear boundaries and minimal coupling.
- Keep functions small and focused. Separate UI, scheduling, persistence, receivers, workers, and root execution.
- Avoid unnecessary frameworks, dependencies, abstractions, and configuration.
- Aim for source files under 500 lines; treat 1,000 lines as a soft ceiling.

## Architecture documentation
- Keep `ARCHITECTURE.md` current after every completed task.
- Describe the current architecture, data flow, state, and important decisions. Do not append a dated changelog.
- Keep platform behavior and scheduler guarantees documented in `docs/`.

## Android constraints
- Respect Android lifecycle, exact-alarm access, background execution limits, and API-level differences.
- Explain special app access before opening Android Settings, then re-check it when the activity resumes.
- Alarms are one-shot and must be restored after boot, time changes, timezone changes, app replacement, and exact-alarm permission grants.
- Persist enough state to prevent duplicate execution and reboot loops.
- Root operations must use a fixed, non-user-controlled command. Never build a shell command from arbitrary UI input.
- Do not claim a scheduled reboot is reliable on every ROM. Surface root failures and scheduler limitations clearly.
- Add unit tests for deterministic scheduling logic. Never claim tests or device behavior were verified unless actually run.

## Security
- Never commit release keystores, passwords, tokens, or machine-specific files.
- Keep one stable signing key for the lifetime of the app. See `docs/RELEASE_SIGNING.md`.

## Before finishing
1. Review the diff for unrelated files and secrets.
2. Run unit tests and the debug build when possible.
3. Update `ARCHITECTURE.md` and behavior docs.
4. Report exact verification results and remaining limitations.
