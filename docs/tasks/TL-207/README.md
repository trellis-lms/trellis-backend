# TL-207 — [BE] Video transcripts: one transcript model, shared video library, source error codes and metrics

Jira: [TL-207](https://tama-nguyen.atlassian.net/browse/TL-207). Status: Done (Jira, checked
2026-12-27). Repository: trellis-backend; phase B with the fixes of §12.9 is on `main` (PR 31,
`26631e73`), and the settled-call count followed in PR 33 (`850f49e3`).

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [caption-sources-backend-plan.md](caption-sources-backend-plan.md) | §12 is the implementation brief (2026-12-23); drafted 2026-12-21, checked against the web mock 2026-12-22 (§11: history grouped per save, usage per paying account, `availableLanguages`; teacher edits moved to TL-197). Caption source policy, encrypted provider keys, daily caps, usage, error codes and metrics. Implemented on the branch; review fixes in §12.9 | `trellis-learning-content` feature `video` (`video_transcript.caption_source`, `available_languages`, `TranscriptFailureCode`); tables `caption_source_*`, `caption_provider_key`; `trellis-platform` (shared cipher); `trellis-identity` (mail cipher, `UserDisplayNames`); changesets `learning-content/008` onward, `permission` rows, `database.dbml`; `/api/video-caption-sources`; OpenAPI and client packages | `ff0feaa`, `89dd4e8`, `8d32767`, `f277785`, `dbb0637`, `e28ab9a` |
| [backend-integration-roadmap.md](backend-integration-roadmap.md) | Order approved 2026-12-22; rewritten 2026-12-23 against `main` of both repos, the mock and the QA cases: one sequence, finished tickets as one line, REST instead of GraphQL, the owner's decisions folded in, the 17 accepted on 2026-12-23 listed in §6. Held here because no folder owns the whole order | all modules: `trellis-classroom` (new), `trellis-assessment`, `trellis-learning-content` (video lessons, review), `trellis-notification`, `trellis-platform` (picture storage), `trellis-app` (mixed reads); tickets TL-188, TL-201, TL-50, TL-51, TL-184, TL-187, TL-189, TL-29, TL-178, TL-30, TL-179, TL-197, TL-190, TL-31, TL-213, TL-182, TL-216, TL-217, TL-218, TL-219, TL-210, TL-166, TL-167, TL-185 | none |

A request for a language the video has no captions in ends `LANGUAGE_UNAVAILABLE` with
`fallbackTranscriptId`: the ready transcript of the captions the video does have, kept under their own
base language and shared by everyone who asks for that video.

Related: TL-208 (worker and overall design, `docs/tasks/TL-208/caption-sources-plan.md` in trellis-ai, PR 13),
TL-205 and TL-206 (product decisions and UI definition, in trellis-web), TL-197 (teacher video lessons,
which now own the lesson's own copy of the transcript), TL-157 (transcript hardening, same feature),
TL-202 (permission table, merged).
