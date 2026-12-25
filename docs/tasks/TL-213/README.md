# TL-213 — [BE] Take an exam from a public link: round link code, signed-in non-members and guests

- Jira: https://tama-nguyen.atlassian.net/browse/TL-213
- Status: slice 1 (schema and `Taker`, no behaviour change) built on `feat/TL-213-guest-links` (local, not pushed); slices 2 to 7 not started

| Document | Purpose | Status | Affects |
| --- | --- | --- | --- |
| [guest-links-plan.md](guest-links-plan.md) | Rules, data, API, backend and web changes, slices | Current; slice 1 built | `trellis-assessment`, `trellis-app` (changesets `012` to `015`); later slices also `trellis-common`, `trellis-platform`, OpenAPI contract, web |
