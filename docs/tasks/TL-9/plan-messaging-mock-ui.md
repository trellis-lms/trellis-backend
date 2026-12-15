# Rebuild learner and instructor messaging

Jira storage owner: [TL-9 — [EPIC-08] Practice, Personalization & Analytics](https://tama-nguyen.atlassian.net/browse/TL-9).

> **Outcome** (checked against `origin/main`, 2026-12-15)
> Done (mock UI): messaging rebuild C0-C3 in trellis-web (`9b038d1`). Open: runtime integration.

Owner amendment 2026-12-02: rebuild the existing Chat page immediately after Admin P4,
before Admin P5. Add recall, read receipts, image messages, GIFs, stickers and the supporting
messaging workflows. This is an owner-requested extension to the learner UI plan, not an
assertion that TL-9 already specifies human messaging. A focused Jira search found no human
messaging story; no issue is created, edited or marked complete by this document.

## Evidence and separation

Frontend baseline `d1f5c1c`, backend evidence baseline `5bf7a12`. The existing route
`/[locale]/learn/messages` is protected and shares LearningShell with learner/instructor
navigation. `MessagesPage.tsx` displays three fixture threads and only the latest incoming
message; its composer and Send button are disabled. Thread selection works, unread counters
are static. No messaging contract, upload transport, persistence or realtime service is present.

This plan replaces that human-to-human message screen. AI Tutor chat (TL-46/47), source
citations and hallucination reporting remain separately owned by the existing
[Learner plan](plan-learner-mock-ui.md). Human read receipts never stand in for AI response status.
The [Admin plan](../TL-124/plan-admin-mock-ui.md) keeps its P1–P6 meanings.

## Mock scope and acceptance

| Surface | Reviewable behavior |
| --- | --- |
| Inbox | Search people/course/latest available content; all/unread/pinned filters; unread count updates when opened; pin/mute toggles; current selection and draft indicator; honest offline/unavailable states |
| Conversation | Full alternating transcript; timestamps, sender and course context; own messages distinguish sending/sent/delivered/read/failed; replies resolve the current target, including removed/hidden targets |
| Composer | Controlled per-conversation drafts; multiline text; explicit Send and Ctrl/Cmd+Enter outside IME composition; no empty send; bounded length; pending duplicate guard; failed send retry preserves the original local message and does not create another |
| Images | FileInput picker/drop area; PNG/JPEG/WebP/GIF allowlist, 5 MiB per file and four attachments; local preview before send, remove/clear, image-only message, accessible full preview; unsupported/oversize/count errors; no upload, external fetch or persistent browser storage |
| GIF and stickers | Small bundled catalog with searchable names; preview/remove before send; GIF remains paused until played, reduced-motion safe; sticker is a structured preset with accessible label; no third-party search/tracking or external catalog requests |
| Message actions | Astryx adaptive menu for reply, edit own text, reaction toggle, copy available text, save/unsave, recall own eligible messages, remove from own view; menus work by touch and keyboard, never hover-only |
| Recall and editing | Reasonable visible demonstration policy: own successful messages within a named 15-minute window; confirmation distinguishes recall for everyone from hide locally. Recalled content/attachments/reactions disappear from transcript, quote previews, search and media. Tombstone stays. Editing keeps a visible edited label; historical acknowledged read state is not reset |
| Discovery | In-conversation search and saved/media views; no results state with clear-filter action. Recalled/hidden messages cannot reappear through secondary views |
| Safety and settings | No new contact discovery, forwarding, groups, calls, voice recording or backend moderation assumed. Thread preferences are local pin/mute/read-receipt display settings. Read receipt off shows delivered, never falsely unread. No claim that recall erases screenshots or notifications already seen |
| Demonstration controls | Collapsed separate panel: connection online/offline, next-send failure, simulate delivery/read, peer typing/arrival, loading/empty/error/not-found, reset. Real read receipt only advances from explicit seeded/simulated peer evidence, never because the sender opens their own thread |
| Responsive and a11y | Two panes on desktop; one pane with Back to conversations on mobile, no horizontal primary navigation; contained transcript scrolling, composer accessible above mobile keyboard through ordinary page flow; focusable menus/dialogs, named images/stickers/reactions, text status and live send feedback |
| Locale and DS | All interface copy and aria labels in vi/en/zh; fixture conversation text remains content. Astryx Chat family/List/FileInput/DropdownMenu/Dialog/controls and existing Trellis tokens. No added theme, palette or UI dependency |

These timing/size rules are named **demonstration defaults**, not a new runtime product contract.
A real integration needs server-owned policy, membership checks, monotonic receipt ordering,
idempotent sending, attachment scanning/storage/expiry, rate limits and reconnect reconciliation.
None is claimed to exist after this UI work.

## Implementation slices

1. **C0 — Model/frame:** typed messaging fixtures, constants and pure transitions; reuse current
   protected route and LearningShell; inbox/transcript/composer with five screen states.
2. **C1 — Reliable conversation:** local pending/sent/failure/retry, receipts, thread drafts,
   reply/edit/recall/hide/reactions/saved search; enforce ownership/state in transitions.
3. **C2 — Media and polish:** local images with object URL lifecycle, bundled GIF/sticker picker,
   accessible previews, preferences, mobile back navigation and separate scenario controls.
4. **C3 — Verify and publish checkpoint:** review source, run repository gates and manually exercise
   all workflows, 375px/desktop/light/dark/vi/en/zh. Commit and push a coherent Chat checkpoint
   only after passing, then resume Admin P5. Do not add feature tests under T5.

One Chat commit may contain C0–C3 because they form one complete reviewable behavior. The owner
requested per-phase commits; the completed Admin P4 commit stays unchanged and Chat stays separate.

## Affected files and integration

- `trellis-web/src/entities/messaging/`: fixture read models and deterministic transitions, no API layer.
- `trellis-web/src/features/messaging/{pages,components,hooks,shared}/`: messaging UI and object URL ownership.
- Existing `learn/messages/page.tsx` renders the rebuilt feature; remove the superseded learner page.
- `trellis-web/src/i18n/messages/{en,vi,zh}/messaging.json`, namespace/type registration.
- `trellis-web/public/images/messaging/`: self-contained fixture GIF and poster assets, with source note.
- FE task verification and this task impact index record actual gates, limitations and commit.
- Shared shell changes only when needed for the route; preserve existing mobile Menu convention.

No changes to backend, generated clients, contracts, real accounts, user permissions or Jira.

## Verification matrix

- Send text and attachment-only; whitespace/length/type/size/count rejection; multiple quick submits.
- Failure followed by retry uses the same message ID; switching threads preserves each draft and
  attachment selection; resetting/unmounting releases local object URLs.
- Sent → delivered → read advances monotonically; receipt-off masks read status. Opening the
  sender view never invents a peer receipt. Offline sending fails visibly and can retry online.
- Edit and recall own eligible messages; reject incoming/failed/expired/recalled targets. Cancel
  confirmation leaves content unchanged. Hide only removes local content and has distinct copy.
- Recall a quoted/image/reaction/saved message; all secondary surfaces show its tombstone or omit it.
- Pin/mute, unread filter/mark read, saved/media/search, typing and incoming simulation stay consistent.
- GIF opt-in playback and poster; sticker label; image preview close/focus return; keyboard/IME flow.
- Five screen states, empty inbox/conversation/search, long text, narrow width, dark mode and all locales.
- Required FE gate: contracts, typecheck, lint, Prettier, existing tooling tests, locale parity,
  production build and bundle budget. Do not raise the budget to fit this feature.

## Owner visual corrections — 2026-12-02

Use small Messenger-like inline stickers, compact message density and composer. The first visual
iteration was too large. Bubble maximum width must respect its column including avatar space;
short locale-aware times and non-wrapping receipt groups prevent mobile overflow. Conversation
search/filter controls use progressive disclosure. LearningShell mobile navigation opens as an
Astryx right-side drawer instead of pushing the chat down. Verify 375px and tablet geometry,
not only the document scroll width: the transcript must not clip overflowing message children.

## Implementation checkpoint

Chat C0–C3 implemented in `trellis-web` on `feat/TL-9-messaging-mock`. See the
[FE verification](../../../../trellis-web/docs/tasks/TL-9/verification-messaging-mock.md).
The owner’s compact-sticker and mobile-overflow corrections are included. Conversation/pickers/
review controls and mobile navigation load on demand; the active component dictionary is supplied
from the server. Required FE gates pass with no hard bundle failures; budget thresholds unchanged.
This checkpoint does not complete AI Tutor or the other Learner phases.
