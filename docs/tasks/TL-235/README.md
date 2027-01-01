# TL-235 — [BE+AI+FE] Public video library from pasted links, sorted automatically

Jira: [TL-235](https://tama-nguyen.atlassian.net/browse/TL-235)

Status: in progress. The backend is on branch `feat/TL-235-public-videos`; the trellis-ai worker and
the web screens come in a later round.

| Document | Purpose / status | Affected modules and contracts |
| --- | --- | --- |
| This README | Backend design and what the later rounds need | `trellis-learning-content` feature `video`; changesets `learning-content/028`–`032`, dev `011`; `database.dbml`; event `video.public.sort-requested` v1; `/api/videos/public`, `/api/admin/videos`; OpenAPI and client packages |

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
- The list is read with `video-study:use` or `public-video:moderate`, so a moderator sees what
  they moderate.
- Facet counts cover everything the search matches, whatever filters are chosen.
- The `language` filter and facet mean the language **spoken** in the video
  (`video_source.spoken_language`), not the one a transcript was asked in. It is a base subtag:
  regions and scripts are folded (`en-GB` is `en`; `zh-Hans` and `zh-Hant` are one `zh`). The
  worker reports it; until then it is taken from automatic captions only, since a manual track can
  be a translation. Unknown stays null: the video is listed, but in no language group.
- Search on title and channel ignores accents and case (`unaccent`). No index serves the
  contains-match; `pg_trgm` is the step if the list grows large.
- One sort request per video. Videos stored before this are counted and given their transcript by
  changeset `029`; `PublicVideoSortBackfillWorker` then sends their requests in batches.

## Groups, outcomes and the admin's choice

- Every listed video is in one topic group: those without a topic are `OTHER`, read last
  (`/api/videos/public/sections`, `?topic=OTHER` and the topic facet).
- The worker gives a topic and a kind whenever there is anything to read, and reports how each
  attempt ended (`sort_outcome`: `SORTED`, `GUESSED`, `NOT_SORTABLE`, `FAILED`) with the scores or
  the error's class. A failure goes to `PUT /api/videos/public/{videoId}/sort-failure` and leaves
  the groups alone. `GET /api/admin/videos/review` lists the `GUESSED`, `NOT_SORTABLE` and `FAILED`
  ones no admin has chosen a topic for.
- A topic or kind an admin set (`PUT /api/admin/videos/{videoId}/groups`) is `ADMIN` and no sort
  replaces it. `POST /api/admin/videos/{videoId}/sort` asks again; while one request is out (up to
  an hour) it answers 409.

## Availability checked again

A listed video can turn private or stop allowing embedding, and a check can be wrong. The
sort-backfill job emits `video.public.availability-requested` v1 (the video id only) for every video
with a reported availability that an admin has not hidden:

- listed: `trellis.video.public-sorting.recheck-after` (P30D) after the last request;
- kept off the list by its availability: `…unlisted-recheck-after` (P90D), so it can come back.

The worker answers `PUT /api/videos/public/{videoId}/availability`, which writes availability only:
groups and spoken language are never touched. An old worker does not subscribe to the event. No new
column: `sort_requested_at` carries the time.

Cost with the worker's actor on the free plan, per 100 videos each time: about 0.10 USD for listed,
unlisted, non-embeddable or age-gated ones, and 0.11 USD for private or removed ones.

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
   `{kind, topic, level, spokenLanguage, availability: {privacy, embeddable, ageRestricted}}`. A group
   that is not clear is `null`. `spokenLanguage` is a BCP 47 tag, left out when unsure (that keeps
   what is stored). The sample of a `MANUAL` track can be a translation, so its text alone does not
   show what is spoken. When `availabilityKnown` is false it must report `availability`; that is the only
   way videos stored earlier become listed.
   - `kind`: `TALK`, `INTERVIEW`, `NEWS`, `VLOG`, `LESSON`, `STORY` (animation too), `SONG`.
   - `topic`: the review word topics (`WordTopic`).
   - `level`: `A1`, `A2`, `B1`, `B2`, `C1`, `C2`.
4. Length band is computed by the backend: `SHORT` under 4 minutes, `MEDIUM` under 20, else `LONG`.
5. Accuracy on real videos is still to be measured before the worker sets thresholds.
