# TL-201 — [BE] Exam builder backend: map item sets to the text exam builder, with pasted images

Jira: [TL-201](https://tama-nguyen.atlassian.net/browse/TL-201). Status: In Progress since 2026-12-24.
Repository: trellis-backend, branch `feat/TL-201-exam-pictures`; web branch `feat/TL-201-exam-pictures-web`.
The exam builder part of the title was delivered by TL-27; this folder covers the pictures.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [exam-pictures-plan.md](exam-pictures-plan.md) | Written 2026-12-24 from roadmap §4.1 and §3 of the old exam-builder plan (`d07b2a8`, never merged); D1 changed by the owner the same day to presigned uploads. Storage port, a picture table, presigned upload with a byte check, authorized reads, references per field, clean-up, and the web picture button turned back on. Implemented; see the notes below | `trellis-platform` (`media` feature, `ObjectStorage` port), `trellis-assessment` (references on content save, `EXAM_TOO_MANY_PICTURES`), `trellis-app` (S3 adapter, `/api/media`, changesets `platform/media/`), compose (MinIO CORS, public endpoint), ADR 0021, web `examText` | see the branch |

## Implementation notes (where the code met what the plan did not foresee)

- **References belong to the question revision**, not to the exam: `media_ref` owner is
  `(assessment, QUESTION_REVISION, <revision id>)`. Exam revisions are immutable and pin question
  revisions, which copies share between exams. References replaced per exam would let the clean-up
  delete a picture that an older exam revision (and later a round pinned to it) still shows. A
  question revision never changes, so its references are written once; a re-save that edits a
  question writes the new revision's references and the old revision keeps its own.
- **Token format** is the web editor's `![caption](img:<ref>)`, not `[img:<ref>]`: the mock's format
  stays (D11). The server reads refs from prompt (PROMPT), options, statements, pair entries and
  items (CHOICE), explanation (EXPLANATION) and accepted answers (ANSWER).
- **Error codes**: an unknown or foreign picture in saved content is 422 `MEDIA_REF_NOT_FOUND`; a
  read of someone else's picture is 404 `MEDIA_NOT_FOUND` (one code cannot carry two statuses). A
  confirmation before the bytes arrived is 422 `MEDIA_UPLOAD_INCOMPLETE` and keeps the row.
- **Signing** is hand-written SigV4 (the setup signer, generalised) rather than the AWS SDK.
- **CORS**: setup writes the bucket's CORS rules where the provider supports it (R2); MinIO has no
  per-bucket CORS, so compose sets `MINIO_API_CORS_ALLOW_ORIGIN`.
