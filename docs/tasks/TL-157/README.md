# TL-157 — [VID-02] Harden asynchronous video transcript acquisition

- Jira: https://tama-nguyen.atlassian.net/browse/TL-157
- Status: In Progress (verified locally, not yet merged or deployed)

| Doc / module | What it holds | Commit |
| --- | --- | --- |
| this file | verification evidence and the two new limits | backend branch `fix/TL-157-transcript-hardening` |
| `trellis-learning-content` | daily transcript limit per person, `AVAILABILITY` spend cap | same |
| trellis-ai `video-public-sort` | reserves and settles every paid availability run | `088d9df` |
| trellis-web | admin settings and the refusal message | branch of the same name |

## Added

- **New transcripts per person per UTC day** (`dailyRequestsPerUser`, default 30, 0 to 10 000,
  edited on the caption sources page). Only a request that queues work counts: a ready, pending or
  not-yet-retryable transcript costs nothing. Refusal: 429 `VIDEO_TRANSCRIPT_DAILY_LIMIT`.
- **`AVAILABILITY` source** (default cap US$0.05 a day): the paid availability check now reserves
  and settles like a caption source. When the cap is used up the worker calls
  `PUT /api/videos/public/{videoId}/availability/deferral`; the existing sorting sweep asks again
  from the next 00:00 UTC. Nothing is retried or dead-lettered.
- **One Apify key.** The availability check uses the account connected on the admin page (the
  sorting worker's own token is gone), and the page shows it as not connected until then; without a
  key the check is put off the same way.
- **`attempt` is required** on the transcript result, so an answer to an earlier request is always
  told apart.

## Evidence (27 December 2026)

Throwaway `qa-stack.sh --profile full` (Kafka transport), removed afterwards. The transcript worker
ran from trellis-ai with only the YouTube source on; no Apify or Supadata call was made.

| Case | Request | Result |
| --- | --- | --- |
| success | `POST /api/video-transcripts` jNQXAC9IVRw/en | 202 PENDING → READY, 4 segments, source YOUTUBE |
| same video again | same | 200 READY, no new work, not counted |
| no such video | aaaaaaaaaaa/en | 202 → FAILED `VIDEO_UNAVAILABLE` |
| no captions in the language | jNQXAC9IVRw/ko | 202 → FAILED `LANGUAGE_UNAVAILABLE` |
| provider failure (worker given a dead proxy) | 8jPQjjsBbIc/en | 202 → FAILED `UPSTREAM_ERROR`, event in `video.transcript.requested.dlq` |
| asked again inside the retry delay | same | 200, the failure stands |
| retry after the delay (20 s here) | same | 202 PENDING attempt 2 → READY, 137 segments |
| callback for attempt 1 while attempt 2 is pending | `PUT /api/video-transcripts/15/result` | 409 `VIDEO_TRANSCRIPT_RESULT_STALE`, row unchanged |
| callback for attempt 1 after attempt 2 succeeded | same | 409, row unchanged |
| duplicate callback, same attempt (READY and FAILED) | `PUT /api/video-transcripts/2/result` | 200 with the stored transcript, unchanged |
| callback without credential / wrong internal key | same | 401 |
| callback with a learner token | same | 403 |
| limit reached, new video | `POST /api/video-transcripts` | 429 `VIDEO_TRANSCRIPT_DAILY_LIMIT`; the web page shows the message |
| limit reached, ready video | same | 200 |
| availability reservation by the transcript worker | `POST /api/video-caption-sources/AVAILABILITY/reservations` | 403 |
| by the sorting worker, cap 50 000 micros: 30 000, repeat of the key, 30 000, 20 000 | same | granted, granted, refused, granted |

Rows after the run (without the seeded row):

```
video_transcript
 id | youtube_video_id | lang | status |     failure_code     | attempt | version | caption_source
  2 | jNQXAC9IVRw      | en   | READY  |                      |       1 |       2 | YOUTUBE
  4 | aaaaaaaaaaa      | en   | FAILED | VIDEO_UNAVAILABLE    |       1 |       2 |
  5 | dQw4w9WgXcQ      | en   | READY  |                      |       1 |       2 | YOUTUBE
  8 | jNQXAC9IVRw      | ko   | FAILED | LANGUAGE_UNAVAILABLE |       1 |       2 |
 12 | 9bZkp7q19f0      | en   | FAILED | LANGUAGE_UNAVAILABLE |       2 |       4 |
 15 | 8jPQjjsBbIc      | en   | READY  |                      |       2 |       4 | YOUTUBE

caption_source_reservation (AVAILABILITY)
 availability:three | RESERVED | 20000 |
 availability:one   | SETTLED  |  1000 | SUCCEEDED
```

The deferral and the required `attempt` were added after that run and are covered by
`PublicVideoTest` (PostgreSQL) and the trellis-ai tests, not by a run of the sorting worker.

Not verified: a real Apify availability run, the paid caption sources, and a deployed environment.
