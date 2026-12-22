# TL-207 — [BE] Video transcripts: one transcript model, shared video library, source error codes and metrics

Jira: [TL-207](https://tama-nguyen.atlassian.net/browse/TL-207). Status: To Do, observed 2026-12-22.
Repository: trellis-backend, no branch yet; the documents are written against `origin/main` at
`46654b7` (TL-159, TL-160 and TL-202 merged). Documents only, uncommitted; no Jira write.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [caption-sources-backend-plan.md](caption-sources-backend-plan.md) | Draft for owner approval, 2026-12-21; checked against the web mock 2026-12-22 (§11: history grouped per save, usage per paying account, `availableLanguages`; teacher edits moved to TL-197). Caption source policy, encrypted provider keys, daily caps, usage, error codes and metrics. Nothing is implemented | `trellis-learning-content` feature `video` (`video_transcript.caption_source`, `available_languages`, `TranscriptFailureCode`); tables `caption_source_*`, `caption_provider_key`; `trellis-platform` (shared cipher); `trellis-identity` (mail cipher, `UserDisplayNames`); changesets `learning-content/008` onward, `permission` rows, `database.dbml`; `/api/video-caption-sources`; OpenAPI and client packages | none |
| [backend-integration-roadmap.md](backend-integration-roadmap.md) | Proposal for owner approval, 2026-12-22, re-checked against the web mock at `e8d1b36` (exams before classes, review before video lessons, "Ôn bài" added). Order of backend tickets from the approved mock UI in two tracks (classes and exams; video, review and inbox), module placement, review of assessment PR 21 and the TL-27 branch, cross-ticket rules, open questions. Held here because no folder owns the whole order | all modules: `trellis-classroom` (proposed), `trellis-assessment`, `trellis-learning-content` (video lessons, review), `trellis-notification` (inbox), `trellis-app` GraphQL; tickets TL-177, TL-188, TL-27, TL-28, TL-212, TL-189, TL-29, TL-30, TL-190, TL-213, TL-197, TL-50, TL-51, TL-184, TL-187, TL-182, TL-209, TL-207 | none |

Related: TL-208 (worker and overall design, `docs/tasks/TL-208/caption-sources-plan.md` in trellis-ai, PR 13),
TL-205 and TL-206 (product decisions and UI definition, in trellis-web), TL-197 (teacher video lessons,
which now own the lesson's own copy of the transcript), TL-157 (transcript hardening, same feature),
TL-202 (permission table, merged).
