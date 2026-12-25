# TL-235 — [BE+AI+FE] Public video library from pasted links, sorted automatically

Jira: [TL-235](https://tama-nguyen.atlassian.net/browse/TL-235)

Status: in progress. The backend is on branch `feat/TL-235-public-videos`; the trellis-ai worker and
the web screens come in a later round.

| Document | Purpose / status | Affected modules and contracts |
| --- | --- | --- |
| This README | Backend design and what the later rounds need | `trellis-learning-content` feature `video`; changesets `learning-content/028`–`030`, dev `011`; `database.dbml`; event `video.public.sort-requested` v1; `/api/videos/public`, `/api/admin/videos`; OpenAPI and client packages |

## Design

- The list lives on `video_source` (one row per YouTube video). Nothing records who pasted a video.
- Listed means: a READY transcript, a title, reported `PUBLIC`, embeddable, not age restricted, and
  not hidden. An unknown value is never listed. Made-for-kids is not looked at: it says who the
  video is for, not that it cannot be shown.
- The title, channel and duration come from the transcript worker only, never from a browser.
- The list opens one transcript per video: without a translation first. Clients open it by
  `transcriptId` (`GET /api/video-transcripts/{id}`), which asks nothing of a caption provider.
  `POST /api/video-transcripts` reuses it only with the same `language` and `translateTo`.
- Default order is by `learner_count`, a counter the library's add, import and remove statements
  keep, so a page does not aggregate every library row. Pages are numbered, because the order
  follows a count that moves.
- Facet counts cover everything the search matches, whatever filters are chosen.
- One sort request per video. Videos stored before this are counted and given their transcript by
  changeset `029`; `PublicVideoSortBackfillWorker` then sends their requests in batches.

## Open points for trellis-ai

1. **Availability is not reported yet, so the list stays empty until it is.** The transcript worker
   reads oEmbed, which gives title and channel only. Its result needs `video.privacy`
   (`PUBLIC`, `UNLISTED`, `PRIVATE`), `video.embeddable`, `video.ageRestricted` and, optionally,
   `video.durationSeconds` (otherwise the end of the last caption is used).
2. **The sorting worker** consumes `video.public.sort-requested` v1
   (`contracts/events/video.public.sort-requested/v1.schema.json`): `videoId`, `language`,
   `captionKind`, `title`, `channelName`, `durationSeconds`, `availabilityKnown`, `textSample`
   (first 6,000 characters), `sampleEndMs`, `requestedAt`.
3. It answers `PUT /api/videos/public/{videoId}/groups` as a service account with the
   `video-sort-worker` role (dev user `video-sort-worker@example.test`):
   `{kind, topic, level, availability: {privacy, embeddable, ageRestricted}}`. A group that is not
   clear is `null`. When `availabilityKnown` is false it must report `availability`; that is the only
   way videos stored earlier become listed.
   - `kind`: `TALK`, `INTERVIEW`, `NEWS`, `VLOG`, `LESSON`, `STORY` (animation too), `SONG`.
   - `topic`: the review word topics (`WordTopic`).
   - `level`: `A1`, `A2`, `B1`, `B2`, `C1`, `C2`.
4. Length band is computed by the backend: `SHORT` under 4 minutes, `MEDIUM` under 20, else `LONG`.
5. Accuracy on real videos is still to be measured before the worker sets thresholds.
