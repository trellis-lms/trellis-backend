# TL-213 — [BE] Take an exam from a public link: round link code, signed-in non-members and guests

- Jira: https://tama-nguyen.atlassian.net/browse/TL-213
- Status: slice 1 (schema and `Taker`, no behaviour change) merged to `main` as `b1207964`; slice 2 (link and signed-in takers) merged as `7d6cc9fb`; slice 3 (guests on the API, behind a flag) merged as `c0de5494`; slice 4 (the teacher's side of guests) merged as `0854f434`; slice 5 (retention, sweep, early removal; a cleared guest takes no alias) merged as `d4aeb2be`; slice 7 (a round with a link and no class) built on `feat/TL-213-link-only-round`, not merged; slice 6 (web) not merged here

| Document | Purpose | Status | Affects |
| --- | --- | --- | --- |
| [guest-links-plan.md](guest-links-plan.md) | Rules, data, API, backend and web changes, slices | Current; slices 1 to 5 merged, slice 7 built | `trellis-assessment`, `trellis-app` (changesets `012` to `016`), `trellis-common` (`ShortCode`), `trellis-classroom`, `trellis-platform` (`OpaqueKeys`, `MediaLinks`, guest address quota), `trellis-identity`, OpenAPI contract; later slices also web |
