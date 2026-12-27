# 0021. Store pictures in a private bucket behind presigned requests

- Status: accepted
- Date: 2026-12-24

## Context

Teachers paste pictures into exam text (TL-201); lessons and notices will want them too. The
pictures must never be public, their type must be checked from the bytes (SVG can carry script), a
picture in an explanation must not reach a student before release, and drafts that are never saved
must not fill the storage. Production storage is Cloudflare R2, locally MinIO: both speak S3.

## Decision

- **A platform feature, `io.trellis.platform.media`**, owns the `media` and `media_ref` tables, the
  use cases and the clean-up. Its public `api` package gives modules `MediaReferences`,
  `MediaTokens`, `MediaField`, `MediaOwner` and the `MediaAccessPolicy` port. The bytes sit behind
  the `ObjectStorage` port, which `trellis-app` implements over `trellis.storage.s3.*`.
- **Upload with a presigned PUT.** `POST /api/media/uploads` checks the declared type and size,
  creates a PENDING row and signs a PUT (5 minutes) that covers the content type and length. The
  browser sends the bytes to storage. `POST /api/media/uploads/{id}/complete` reads the size (HEAD)
  and the first 64 KB (ranged GET): PNG, JPEG, WebP or GIF by magic number, with width and height
  when the header holds them. A pass makes the row READY with the real type; a failure deletes the
  object and the row (422 or 413). Calling it again on a READY picture answers the same view.
- **Reads** go through `GET /api/media/{id}/url`, which answers a presigned GET valid for 60 s to the
  owner, or to whoever a module's `MediaAccessPolicy` lets in; everyone else gets 404.
- **References per field.** A module records the pictures its content shows with
  `MediaReferences.replace` in its own transaction; every ref must be a READY picture of the
  author, else 422 and nothing is saved. Assessment records them per question revision, because
  revisions are immutable and exam revisions pin them. A learner's practice set records its own,
  replaced on every save and dropped with the set; no access policy knows that owner, so only the
  author reads them. Learners therefore hold `media:upload`. A `local-` ref is a picture that only
  the writing browser holds: it is left in the text, unchecked.
- **Clean-up**: a scheduled job (every 15 minutes), under a distributed lock, removes PENDING rows
  after 1 hour and unreferenced READY rows after 24 hours, in batches of 100, and logs how many it
  removed. So a picture uploaded but never saved into any content does not stay in storage, and
  neither does one whose last reference was dropped (the age counts from the upload). The windows
  are `TRELLIS_MEDIA_PURGE_PENDING_AFTER` and `TRELLIS_MEDIA_PURGE_UNUSED_AFTER`. Each row is
  locked while it is removed, which waits out a save taking the picture, and the object goes before
  the row, so a storage failure is retried by the next run.
- **Keys** are `media/<owner id>/<UUIDv7>`, never a file name. Signing is hand-written SigV4, which
  MinIO and R2 both accept, signed with the wall clock rather than the application clock.
- **Bucket**: private. Setup writes CORS rules allowing PUT and GET from the app origins
  (`trellis.storage.s3.cors-origins`) where the provider supports them, and a lifecycle rule that
  aborts unfinished multipart uploads. Browsers reach storage at `trellis.storage.s3.public-endpoint`
  when it differs from the endpoint the backend calls. R2 credentials come only from the
  environment.

## Consequences

- The app never holds picture bytes beyond a 64 KB header read; a 5 MB upload costs it nothing.
- A picture used by any saved question revision is kept forever; pictures are not deleted when an
  exam is edited.
- Students get pictures in TL-189 by implementing `MediaAccessPolicy` over the references' fields.
- CORS has to be right on the bucket: MinIO takes it from `MINIO_API_CORS_ALLOW_ORIGIN`.
