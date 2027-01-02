# TL-265 — Deploy production thành code: một nguồn trong git, bỏ mọi chỗ vá tay

Jira: [TL-265](https://tama-nguyen.atlassian.net/browse/TL-265). Status: implemented on
`chore/TL-265-deploy-as-code`, in review; production not switched.

| Document | Purpose and status | Affected modules or contracts | Relevant commits |
| --- | --- | --- | --- |
| This file | Impact index; design and runbook are in [delivery](../../architecture/delivery.md#production-on-one-server) | `build-logic/deploy` (stack, `tool/`, `nginx/`) | not committed yet |

Open: the deploy tool's UI patches stay outside git (private source, public repository).
