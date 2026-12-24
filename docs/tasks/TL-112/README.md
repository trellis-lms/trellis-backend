# TL-112 — [DOCS] Reconcile native authentication with SRS v0.3

Jira: [TL-112](https://tama-nguyen.atlassian.net/browse/TL-112)
Observed 2026-12-24: scope decided and delivered. Native sign-in is the supported way in; OIDC browser
sign-in is TL-171.

## Impact index

| Document | Purpose and status | Affected areas | Relevant commits |
| --- | --- | --- | --- |
| [Authentication and current-user integration](plan-authentication-user-fe-be.md) | **Done.** Implementation checkpoint, and the decision record for the browser session and the verification link | identity REST contract, native sessions, internal delegation, Next.js BFF, localized auth UI, Mailpit verification | `b7abc17`, `eda055d`, merge `0102f5e` |

Related Jira work: TL-113 backend lifecycle, TL-114 session in the BFF, TL-115 end-to-end QA, TL-127 user
management, TL-170 review of the session store at go-live, TL-171 OIDC browser sign-in.
