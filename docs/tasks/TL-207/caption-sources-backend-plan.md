# Caption sources in the backend: plan

Jira: [TL-207](https://tama-nguyen.atlassian.net/browse/TL-207)

Status: draft for owner approval, 2026-12-21; reviewed against the web mock on 2026-12-22 (§11). This
is phase B of the TL-208 plan (`docs/tasks/TL-208/caption-sources-plan.md`, trellis-ai). That plan
holds the reasons and the worker side; this one says what is built here. Its place in the backend
order is step 2 of the [integration roadmap](backend-integration-roadmap.md).

Base: `origin/main` at `46654b7`, which already holds TL-159 (changeset `learning-content/007`),
TL-160 (practice history, no changeset) and TL-202 (the `permission` table, `identity/018`). The
next free changeset of the module is therefore `learning-content/008`, and every new permission is
an `INSERT INTO permission` row in the same changeset that grants it.

The web screen this plan must answer is the admin caption sources page of trellis-web
(`src/entities/adminCaptionSources`, commits `99cea52`, `877333e`, `03b2bce`). Where this plan and
that page disagree, §11 says which one changes.

## 1. Result

An admin orders the caption sources, turns them on and off, sets daily caps, connects the paying
accounts and sees what each account used. The worker obeys within a minute, and cannot pass a cap.

## 2. What the ticket asks and what exists on `main`

| Ticket scope | State | This plan |
| --- | --- | --- |
| Shared video library | Exists: `video_transcript` is unique per video, language and translation target, and a ready one is returned without a fetch | Kept |
| Lines with times, version | Exists (`segments` JSONB, guarded `version`) | Kept |
| Error codes | Six exist (`TranscriptFailureCode`) | Adds the missing ones (§6) |
| Source metrics | None; the backend does not know which source answered | Added (§4, §6) |
| Original and derived script, pronunciation standard, low-confidence marks, teacher's edits | None. The web mock now has teacher video lessons, and it keeps these on the **lesson** (`VideoLessonDraft`: `cues`, `cueFlags`, `convertedFrom`, `reading`), not on the shared transcript | **Moved to TL-197** (video lessons, roadmap step 5B); the shared transcript stays the untouched source (§11) |

Two facts found in the code change the design:

- **A "no captions" answer is final today.** `VideoTranscript.canRetry` covers only
  `UPSTREAM_BLOCKED` and `UPSTREAM_ERROR`. If an admin turns on a new source, the videos that
  failed before would never be tried on it. §5 fixes this.
- **The audit row has no room for "before and after"** (`AuditEntry`: action, aggregate, id). The
  page's change history therefore needs its own small table.

## 3. Tables

Changeset `learning-content/008-caption-source.sql`. `BIGINT` keys from a sequence, ids without
foreign keys (ADR 0004), `TIMESTAMPTZ`.

| Table | Rows | Main columns |
| --- | --- | --- |
| `caption_source_policy` | One (`id = 1`, like `platform_maintenance`) | `version`, `updated_at`, `updated_by` |
| `caption_source_setting` | One per source | `source` unique, `position` unique and deferrable, `enabled`, `daily_cost_cap_micros`, `daily_call_cap`, `resting_until` |
| `caption_provider_key` | At most one per provider | `provider` unique, `ciphertext`, `key_version`, `last_four`, `rejected_at`, `saved_by`, `saved_at` |
| `caption_source_usage` | One per source and UTC day | unique (`source`, `usage_day`), `calls`, `settled`, `successes`, `cost_micros` |
| `caption_source_reservation` | One per call | `reservation_key` unique, `source`, `usage_day`, `state` (`RESERVED`, `SETTLED`), `cost_micros`, `outcome`, `duration_ms`, `created_at` |
| `caption_source_change` | One per change | `change_set_id` (one value per save, so the page shows one history entry with its list of changes), `kind`, `source` or `provider`, `changed_by`, `changed_at` |

`video_transcript` gets a nullable `caption_source`: which source answered. Older rows stay null.

First policy: YouTube, then Supadata, on; Dami, Streamers and deAPI off, each capped at $0.16 a day.

Replacing a key deletes the row and inserts a new one. Its new `id` is the key's revision, so a late
"refused" report about the old key cannot mark the new one.

## 4. Caps under concurrency

Reserve, in one transaction:

1. Insert the reservation; on a repeated key return the first decision and count nothing.
2. Create the day's usage row if it is missing.
3. One conditional update adds the call and its cost only while both stay within the caps. The
   caps are read from the setting in the same statement. PostgreSQL locks the usage row, so two workers
   cannot both take the last cent.
4. No row updated: delete the reservation and answer `granted: false` with the reason.

A source that is off is refused here too, so a worker with an old policy cannot spend.

Settle: one guarded update from `RESERVED` to `SETTLED`, then the difference between real and reserved
cost goes to the usage row **of the reservation's own day**. A second settle changes nothing. An
unsettled reservation stays counted.

Free sources use the same two calls with cost 0, which is what gives them figures. When the backend
does not answer, the worker still uses free sources and skips paid ones.

Usage rows are kept. Reservations are deleted after 30 days by a scheduled job shaped like
`ExpiredPreviewPurgeWorker`.

## 5. Asking again when the sources change

A failed transcript may be requested again when it failed **before** the last change of the policy or
of a key and its code is not `VIDEO_UNAVAILABLE`, `EMBED_DISABLED` or `LOGIN_REQUIRED`. The attempt still
starts only when someone opens the video, so a policy change never sets off a wave of paid calls.

`preferHostedCaptions` stops being a reason to skip the retry delay once the worker follows the
admin's order (phase C); the field stays in event v1.

## 6. Error codes and metrics

New values of `TranscriptFailureCode`: `RATE_LIMITED`, `TIMEOUT`, `INCOMPLETE` (may be asked again)
and `EMBED_DISABLED` (final). They extend the CHECK on `video_transcript`, the OpenAPI enum and the
SDK. The API keeps returning the code; the web maps it to its messages.

The "add a video" screen (TL-206 §4.2) needs one more fact: for `LANGUAGE_UNAVAILABLE` it lists the
languages the video does have ("Video có phụ đề: Anh, Tây Ban Nha"). The result request of a
transcript therefore gains an optional `availableLanguages` (language codes, at most 50), stored in a
nullable `available_languages TEXT[]` on `video_transcript` and returned with the failure. The
worker already sees the track list when it reports this code.

`EMBED_DISABLED` is final here; refusing to **assign** such a lesson (rule R6) is enforced by the
lesson use cases of TL-197, not by this module's transcript.

Micrometer on each settle: a timer `video.caption.source.call` tagged with `source` and `outcome`, and
a counter `video.caption.source.cost`. Tags come from enums only, never a video id.

## 7. Keys

- `AesGcmCipher` in `trellis-platform`, taken from `IdentityMailCipher`. The identity class keeps
  its stored format and calls the shared one, so mail already queued still opens.
- Setting `trellis.video.caption-sources.encryption-key` (`TRELLIS_PROVIDER_KEY_ENCRYPTION_KEY`), with
  an optional previous key for rotation. Both are classified in `SensitiveProperties`. `prod` has no
  default and refuses to start without the key.
- The provider and the key version are authenticated with the ciphertext.
- The key travels as a type whose `toString` is masked. The endpoint does not use `@Idempotent`, which
  would store the request's result.
- The worker's read answers `Cache-Control: no-store`.

New ADR: provider secrets stored in the database. ADR 0015 is taken by the open pull request 21, and
the roadmap may add one for the class module, so this one takes the next free number when it merges.

## 8. API, permissions and code

Base path `/api/video-caption-sources`.

| Method and path | Caller | Permission |
| --- | --- | --- |
| `GET /` : policy, the current UTC day's figures and when it ends, per-source sums of the last 7 and 30 UTC days, key states | admin | `caption-source:manage` |
| `PUT /` with `If-Match` : the whole ordered list; a stale version is 409 | admin | `caption-source:manage` |
| `GET /usage?days=7` or `30` : per provider and UTC day, today included | admin | `caption-source:manage` |
| `GET /changes?first&after` : keyset page | admin | `caption-source:manage` |
| `PUT /providers/{provider}/key`, `DELETE` the same | admin | `caption-source-key:manage` |
| `GET /policy` | worker | `video-transcript:record` |
| `GET /provider-keys` | worker | `caption-source-key:read` |
| `POST /{source}/reservations`, `PUT /reservations/{key}/result` | worker | `video-transcript:record` |
| `PUT /status` : cool-downs and refused keys, naming the key revision | worker | `video-transcript:record` |

- Changeset `009` adds the three permissions to `permission`. `platform-admin` gets the two `manage`
  ones and `transcript-worker` gets `read`; no role gets both `caption-source-key:manage` and `:read`.
- The result request of a transcript gains an optional `source`.
- Use cases under `application/video/usecase/captionsource/` (`SaveCaptionPolicyUseCase`,
  `ReserveCaptionCallUseCase`, ...), one per row above; ports `CaptionSourceQueries`,
  `CaptionSourceRepository`, `ProviderKeyRepository`.
- Key and policy changes are audited: action, source or provider, never the value.
- The page shows names, and `trellis-identity` has no public way to turn user ids into names. A
  read-only `UserDisplayNames` is added to its `api` package and answers many ids in one query.

## 9. Order of work

One branch, `feat/TL-207-caption-sources`; each commit builds alone.

| Commit | Content | Done when |
| --- | --- | --- |
| 1 | Shared cipher, identity uses it, ADR | Mail written by the old code still opens |
| 2 | Policy, settings, changes, permissions, admin read and save | A stale save is refused; a reorder is never half saved |
| 3 | Provider keys | No response, log, audit or change row holds a key, except the worker's read |
| 4 | Reservations, usage, status, metrics, cleanup | Two parallel reservations cannot pass the cap; a repeated key or settle counts once |
| 5 | Error codes, `caption_source` on transcripts, asking again after a change | A video that failed for lack of captions is tried again after a source is turned on, and not before |

Each commit updates `database.dbml`, exports the contracts and regenerates the packages. Gate:
`./gradlew spotlessApply`, the targeted tests, then `./gradlew build`.

Tests: the module's guardrails always run. New behaviour tests need the owner's yes (T5); this plan
asks for five, one per "Done when" above, because they protect money and secrets.

**Can start now.** It needs neither pull request to be merged. Phase C in trellis-ai needs this
contract; the web page needs both.

## 10. Questions for the owner

1. ~~TL-207 also lists script conversion, pronunciation, low-confidence marks and teacher's edits.~~
   Settled by the mock (2026-12-22): they are lesson content and go to TL-197. Jira TL-207's
   description should drop them; that Jira edit is the owner's.
2. Same order for every device? **Proposed: yes.** Then a computer may also use a paid source, which today it
   never does; the caps limit the cost.
3. May the five tests in §9 be written? **Proposed: yes.**

## 11. Check against the web mock (2026-12-22)

Read from `trellis-web` `src/entities/adminCaptionSources` on `feat/TL-215-personalized-video`.

| Mock rule | This plan before | Now |
| --- | --- | --- |
| Five sources, ids `youtube`, `dami`, `supadata`, `streamers`, `deapi`; two paying accounts `apify` (one key for Dami, Streamers and deAPI) and `supadata` | Same | Kept; the enum values are the mock's ids in upper case |
| A save is one history entry with an author and a list of changes (`enabled`, `disabled`, `moved`, `limited`; `keySaved`, `keyRemoved`). Only the source that rose counts as moved | One row per change, no grouping | `change_set_id` added (§3); the use case derives "moved" the same way as `captionChanges` in the mock |
| A source shows one state: active, off, no key, key refused, resting, capped (calls or cost) | `enabled`, `resting_until`, `rejected_at`, usage | Kept; the state is computed in the read, never stored |
| Key: 16 to 200 characters, write-only, only the last four are shown with who saved it and when; a refused key is flagged until replaced | Same | Kept; length check is a validator with these two named constants |
| Usage charts per **paying account** and UTC day, 7 or 30 days, today included; a replaced key continues the series; cost in millionths of a dollar | Per source and day | Stored per source (needed for caps); `GET /usage` sums the sources of each account in SQL |
| A stale save offers the other admin's version | `If-Match`, 409 | Kept; the 409 body carries the current policy so the page can offer it |
| Sample policy: Supadata limited to 3 calls a day (its free plan) | First policy: YouTube and Supadata on, Apify sources off | First policy unchanged; the call cap of 3 is a sensible default for Supadata. **Owner question 4** |
| Language list on "no captions in this language" (TL-206 §4.2) | Missing | `availableLanguages` added (§6) |

4. Should the first policy cap Supadata at 3 calls a day like the mock sample? **Proposed: yes**,
   it matches Supadata's free plan.

## 12. Implementation brief (2026-12-23)

This section updates §§3–9 for `main` as of 2026-12-23. That `main` has PR 27 (inbox, REST only) and
TL-27 (exams, encrypted answer keys, ADR 0018). Where §§3–9 disagree with this section, this section
wins.

### 12.1 Scope of this phase

| Phase (TL-208 §6) | Repo | Ticket | In this phase |
| --- | --- | --- | --- |
| A | trellis-ai | TL-208 | Re-check PR trellis-ai#13 on current `main` and merge it first. Dami stays off by default. |
| B | trellis-backend | TL-207 | Everything in §§3–9 and 12.3 |
| C | trellis-ai | TL-208 | Worker reads the policy and keys, reserves, settles and reports status (12.5) |
| D | trellis-web | TL-207 (web part) | The admin caption sources page on the real API (12.6) |
| E | trellis-ai | TL-208 | **Not in this phase.** Streamers and deAPI adapters; TL-208 stays open for it. |

### 12.2 Owner questions: taken as proposed

The owner delegated planning on 2026-12-23. These are taken as proposed and can still be vetoed:
- §10.2: one order for every device;
- §10.3: the five behaviour tests of §9 are written;
- §10.4: Supadata starts capped at 3 calls a day;
- TL-208 §7.1: same as §10.2.

### 12.3 Backend changes against §§3–9

- **Changesets:**
  - `learning-content/008-caption-source.sql` holds the tables of §3, the `video_transcript` columns `caption_source` and `available_languages`, and the extended failure-code CHECK.
  - `learning-content/009-caption-source-permissions.sql` adds the three permissions (`INSERT INTO permission`) together with their role grants.
  - `database.dbml` is updated in the same commit.
- **ADR:** the next free number, `0019-provider-secrets-in-database.md`.
- **One shared cipher, not three.** `main` now has two AES-GCM codes: `IdentityMailCipher` (identity) and `AesGcmAnswerKeyCipher` (assessment, key ring `<id>:<base64>` plus active id, AAD-bound).
  - Move the key-ring cipher into `trellis-platform` as `AesGcmKeyRing` (seal and open with caller-supplied AAD).
  - Make the assessment cipher and `IdentityMailCipher` thin users of it. Keep their stored formats and AAD byte for byte. Prove it with the existing tests plus one test that opens a value sealed by the pre-move code.
  - Provider keys use the same ring format:
    - `trellis.video.caption-sources.encryption-keys` (`TRELLIS_PROVIDER_KEY_ENCRYPTION_KEYS`);
    - `...active-key-id` (`TRELLIS_PROVIDER_KEY_ACTIVE_ID`, default `v1`).
    - These replace §7's "key plus optional previous key".
    - The AAD is `<key id>/<provider>/<row id>`.
    - `dev` and `test` get a published local key; `prod` has no default.
- **Lombok and REST:** the rules of `AGENTS.md` apply. Use cases go one per row of §8 under `application/video/usecase/captionsource/`; the responses get `web/rest/mapper` mappers. No GraphQL.
- **`UserDisplayNames`** goes in the `trellis-identity` `api` package, answering many ids in one query. The admin page needs names, never raw ids.
- **Rate limits:**
  - the admin endpoints use the sibling admin policies;
  - the worker endpoints are not limited per actor (the internal key);
  - reservations are bounded by the caps themselves.
- **Contracts:**
  - export the OpenAPI and regenerate the npm and PyPI packages in each commit that changes the API;
  - the SDK enum gains the four new failure codes.

### 12.4 Commits (backend branch `feat/TL-207-caption-sources`)

| # | Content | Done when |
| --- | --- | --- |
| 1 | `AesGcmKeyRing` in platform, identity mail and answer keys moved onto it, ADR 0019 | Mail and answer keys written by the old code still open |
| 2 | Policy, settings, changes (`change_set_id`), permissions, admin read and save, `UserDisplayNames` | A stale save is 409 and carries the current policy; a reorder is never half saved |
| 3 | Provider keys (write-only, last four, refused flag, key revision = row id) | No response, log, audit or change row holds a key, except `GET /provider-keys` (`no-store`) |
| 4 | Reservations, usage (per source and UTC day, summed per account in `GET /usage`), status, metrics, the 30-day reservation purge | Two parallel reservations cannot pass the cap; a repeated reserve or settle counts once |
| 5 | Failure codes, `caption_source`, `availableLanguages`, asking again after a policy or key change | A video that failed for lack of captions is tried again after a source is turned on, and not before |

The gate runs after each commit, in order: `./gradlew spotlessApply`, the targeted tests, then `./gradlew build`.

### 12.5 trellis-ai phase C (branch `feat/TL-208-worker-policy`, after PR 13 merges)

- The worker reads `GET /policy` and `GET /provider-keys` through the SDK, caching them for at most 60 s. The environment keys from phase A are used only when the backend cannot be reached and only for dry runs.
- Every call goes through `POST /{source}/reservations` first. A refusal skips that source; afterwards the result is settled with `PUT /reservations/{key}/result`.
- When the backend does not answer, free sources still run and paid sources are skipped.
- Cool-downs and refused keys are reported with `PUT /status`, naming the key revision.
- The result request carries `source`, and `availableLanguages` for `LANGUAGE_UNAVAILABLE`.
- Gate: the repo's own (`AGENTS.md`), including the contract snapshot update.
- Done when: turning a source off on the page stops calls to it within a minute, and a key saved on the page is used within a minute, with no restart.

### 12.6 trellis-web phase D (branch `feat/TL-207-caption-sources-web`)

- Add `CAPTION_SOURCES` to `MOCK_DOMAIN`. Mocked, the page keeps its fixtures; real, it calls the API through the BFF. Use the entity api, queries and mappers pattern, with types from the generated OpenAPI.
- Move the page from `admin-preview` to the real admin area through the nav registry (`appAreas`). Gate it by permission: `caption-source:manage` for the page, `caption-source-key:manage` for the key actions, which are read-only otherwise.
- Behaviour from TL-208 §5:
  - five states, the warnings before saving, the 409 "reload their version" flow;
  - the 7- and 30-day charts per account;
  - vi, en and zh; works at 375 px;
  - no raw ids; names come from the API.
- Re-pin `scripts/contracts.json` to the merged backend commit; run the full web gate and the budget check.

### 12.7 QA

- Create `qa-test-cases/10-caption-sources.xlsx` with the same `build.py` and `data/*.json` flow as the others. Cover the admin page, keys, caps under concurrency, the worker obeying within a minute, failure codes and asking again.
- The edge cases to include:
  - all sources off;
  - a source on with no key;
  - a cap hit mid-day;
  - the UTC day rollover;
  - a refused key;
  - a stale save from two tabs;
  - a key of 15 and of 201 characters.
- Browser test against it before merge, as for TL-27.

### 12.8 Merge order

1. trellis-ai PR 13 (phase A).
2. The backend PR (phase B).
3. The trellis-ai phase C PR, with its contracts updated.
4. The web PR (phase D), re-pinned to the merged backend.

Jira:
- TL-207 is Done after step 4.
- TL-208 stays In Progress until phase E.

### 12.9 Review fixes (2026-12-23), before the pull requests

Review of `e28ab9a` (backend), `f6917a2` (trellis-ai) and `f85fd85` (web). Where this section and
§§3–12.8 disagree, this section wins. The three branches are unmerged, so changesets 008 and 009 and
the contract are changed in place; a local database that already ran them must be reset.

**Backend**

| # | Problem | Fix |
| --- | --- | --- |
| B1 | A video can stay "no captions" for good. The worker follows a policy up to 60 s old, so a failure it reports just after an admin turned a source on is newer than the change and is never asked again | `CaptionPolicyView` gains `changedAt`. The result request gains an optional `sourcesChangedAt`: the `changedAt` the worker followed. A failure stores it in `video_transcript.sources_changed_at` (nullable, changeset 008, DBML), and `failedBefore` compares it with the last change; without it, `completedAt` as today. Not part of `TranscriptView` |
| B2 | A rest can be shortened or cleared by a late report, has no upper bound, and a rest earned by an old key stops the new one | A rest item is `source`, `until` (required) and `keyRevision` (required for a source with an account, else a violation). It only extends (`GREATEST`), is ignored when `keyRevision` is not the saved key's, and may end at most 24 h from now (named constant, validator in a `ValidationPipeline`). Saving or removing a key clears the rests of that account's sources. No report ends a rest any more |
| B3 | Saving and removing a key lock the policy row and the key row in opposite order, and rests and settings are updated in request order: concurrent calls can deadlock | One lock order everywhere: policy row, key rows by provider, setting rows by source name. Removing a key first takes the policy row with a lock-only read (`FOR UPDATE`), and moves `updated_at` only when a key was removed. The status report marks refused keys before it writes rests |
| B4 | The first policy is not the owner's (2026-12-22, web `plan-review-2026-12-22.md`): YouTube, then Dami at $0.16 a day, Supadata on at 3 calls a day | Seed order YOUTUBE, DAMI (on, 160000), SUPADATA (on, 3), STREAMERS (off), DEAPI (off). Dami costs nothing until a key is saved; the page says the key is missing |
| B5 | `GET /provider-keys` also returns refused keys, so a restarted worker tries them again | Return only keys that are not refused |
| B6 | The 008 rollback fails once a row holds a new failure code | Map the rows first: `EMBED_DISABLED` to `VIDEO_UNAVAILABLE`, `RATE_LIMITED`, `TIMEOUT` and `INCOMPLETE` to `UPSTREAM_ERROR` |
| B7 | `preferHostedCaptions` is still described as "hosted captions before YouTube" (event schema, event record, request DTO, command) | Say what is true: the admin's order applies to every device; only a worker run from its local file still uses the hint |
| B8 | `VideoLimits` uses fully qualified `java.time.Duration` and declares constants after the constructor | Import it; constants first |

**trellis-ai**

| # | Problem | Fix |
| --- | --- | --- |
| A1 | `NO_CAPTIONS` is reported as settled although a paid source was capped, resting, unreachable or failed, so the video is not asked again when that source is back | `NO_CAPTIONS` is final only when every enabled source that has a usable key answered. Otherwise the event ends at once with a transient code (the most telling one of the sources that did not answer; `RATE_LIMITED` for a cap or a rest; `UPSTREAM_ERROR` when the backend refused to be asked or the policy was never read), with no pipeline retry and no second paid call. The backend lets a learner ask again after 15 minutes. `LANGUAGE_UNAVAILABLE` stays final: the learner can pick a language the video has. A missing or refused key does not count as "did not answer": saving a key already asks again |
| A2 | A delivered Dami transcript settles at the $0.002 ceiling, not at its $0.0009 price: the chart shows more than twice the spend and the cap is reached early (TL-208 §"settles to the real cost") | Keep the ceiling for the reservation; a new config value holds the price and a success settles with it. A call that ended unclear (timeout, failure) keeps the reserved ceiling |
| A3 | Counterpart of B1 | Send `sourcesChangedAt` with a failure |
| A4 | Counterpart of B2 | Send `keyRevision` with a rest; drop the null rest and the code that forgets a rest after a key change, now that the backend clears it |

**Web:** no behaviour to fix. It re-pins the contract to the merged backend commit; the pinned
`e28ab9a` will not exist after the squash. The pull request names the Vietnamese wording clean-up
("phiên", "duyệt") it carries outside the caption page.

**Checked, nothing to do:** the `ETag` of `GET /api/video-caption-sources` cannot serve stale figures
(the BFF and Spring Security both send `no-store`); mail and answer keys keep their stored format; cap
charging and repeated reserve or settle; attempts and stale results.

**Done when:** each row has a test that fails without the fix, except B7 and B8 (wording and
style) and B3 (a concurrent test only if it is not flaky). The gates of the backend and trellis-ai
are green, and the contracts are exported, regenerated and copied to trellis-ai.
