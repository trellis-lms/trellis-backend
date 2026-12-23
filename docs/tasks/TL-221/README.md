# TL-221 — [INFRA] Capacity on one small VPS: 500–1000 concurrent users, topology, tuning and load tests

- Jira: [TL-221](https://trellis-lms.atlassian.net/browse/TL-221)
- Status: in progress. The research is done and finding F1 is implemented on
  `feat/TL-221-login-hash-cost`, not merged. Nothing has been measured.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [vps-capacity-research.md](vps-capacity-research.md) | Topology, memory budget, load estimates, findings F1–F7, decisions D1–D3, measurement plan. The numbers are estimates. | `config/identity.yml`, `config/persistence.yml`, `config/rate-limit.yml`, `build-logic/docker`, trellis-web deploy | — |
| Branch `feat/TL-221-login-hash-cost` | F1 implemented: bcrypt 10, best-effort rehash on sign-in, capped concurrent hashing with 503 past the wait timeout; sign-in and registration hash outside the database transaction (password reset still inside, follow-up). | `trellis-identity`, `config/identity.yml`, `SensitiveProperties`, `docs/guide/rate-limiting.md` | this branch |
