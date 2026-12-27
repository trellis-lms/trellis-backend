# TL-165 — [ADM] Monitor session conflicts and authorize exam session recovery

[Jira](https://tama-nguyen.atlassian.net/browse/TL-165) · Status: implemented on
`feat/TL-165-session-conflicts`, not merged.

| Part | Purpose / status | Affected modules and contracts |
| --- | --- | --- |
| [ADR 0024](../../adr/0024-exam-device-binding.md) | Binding, recovery and who may watch them | `trellis-assessment`: `GET /api/exam-devices/events`, `/locks`, permission `exam-device:read`, changesets assessment 028–029 |
| Session revocation | Reuses the user-administration endpoints of TL-127 | `trellis-identity`: emergency recovery accounts answer 403 `ACCOUNT_PROTECTED` to revoke and suspend, recorded as security events |

Commits: the single commit that adds this folder.
