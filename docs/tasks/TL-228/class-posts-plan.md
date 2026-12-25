# Class posts: plan

A teacher writes a post on the class page; the students of that class read it on theirs.
Not included: comments, reactions, files, scheduling, "seen by" counts.

## Rules

1. A post belongs to one class. Writing one for several classes makes one post per class, in one transaction: each is then edited, pinned and deleted on its own. All classes must be the caller's and active, or nothing is written.
2. Title 1-160 and body 1-10000 characters after trimming, plain text. A title is one line: line breaks and tabs are refused in it. The server stores the text as typed (line breaks of a body kept, control characters other than line breaks and tabs refused) and never returns HTML; the web turns `http(s)` links into links.
3. State `DRAFT` or `PUBLISHED`. A draft is visible to its teacher only. Publishing is one way; `published_at` is set once.
4. Publishing tells every active member of the class through the inbox, once (dedupe key: the post id). Saving a draft, editing, pinning and deleting tell nobody.
5. Editing title or body of a published post sets `edited_at`; an edit that changes nothing does not. Pinning never sets it.
6. Up to 3 pinned published posts a class; one more is a 409. An edit, pin or unpin that changes nothing succeeds, leaves the version and writes no audit row.
7. Deleting removes the row for good, and is audited. A notice that points at a deleted post opens "no longer there" (404).
8. A student reads published posts of a class while an active member, including those from before joining. After removal, or for someone else's class: 404.
9. An archived class is read-only: write, edit, publish, pin and delete are refused with the module's archived error.
10. Edits, publishing, pinning and deletion use `If-Match`; a stale version is the module's version error. Creating takes an `Idempotency-Key`.

## Data

`classroom/004-class-post.sql`, table `class_post`: `id`, `class_id`, `author_id`, `title`, `body`, `state`, `pinned_at` (null = not pinned), `published_at`, `edited_at`, `version`, `created_at`, `updated_at`. Checks: state values, `(state = 'PUBLISHED') = (published_at IS NOT NULL)`, a pin only on a published post, lengths. No foreign key. Indexes for the two lists below, checked with EXPLAIN on a class with many posts. The pin limit must hold under two requests at once (lock the class row or an equivalent the module already uses).

## API

| Call | Who | Notes |
| --- | --- | --- |
| `POST /api/class-posts` | teacher | `{classIds[1..50], title, body, publish}` → 201 list of the created posts |
| `GET /api/classes/{id}/posts?state=&first=&after=` | teacher | keyset page: pinned first (newest pin first), then newest by published or created time; drafts included unless `state` says otherwise |
| `GET /api/class-posts/{id}` | teacher | ETag |
| `PUT /api/class-posts/{id}` | teacher | `{title, body}` |
| `POST /api/class-posts/{id}/publication` | teacher | publishes a draft |
| `PUT /api/class-posts/{id}/pin`, `DELETE …/pin` | teacher | |
| `DELETE /api/class-posts/{id}` | teacher | 204 |
| `GET /api/me/classes/{id}/posts?first=&after=` | student | published only, same order |
| `GET /api/me/class-posts/{id}` | student | with `classId` and `className` |

Teacher view: `{id, classId, title, body, state, pinned, publishedAt?, editedAt?, createdAt, updatedAt, version}`. Student view: `{id, classId, className, authorName?, title, body, pinned, publishedAt, editedAt?}`. Existing permissions: `class:read`, `class:manage`, `class:join`.

Rate limit writes with the module's own policy pattern. Audit create, edit, publish, pin, unpin and delete with ids only, never the text.

## Notice

Inbox kind `CLASS_POST`, target type `CLASS_POST` with the post id; subject = post title, context = class name, built like `JoinNotices`. For a large class follow what round notices do with many recipients.

## Web

Teacher: "Posts" section on the class page with composer (this class preselected, more classes selectable), draft/publish, edit, pin, delete, pages. Student: the same list, read only, on the class page, and `/learn` page for one post that the bell opens. Mock store and server share the screens.

## Tests

Each rule above once through the API, and: two pins at once at the limit, a second publish, a removed student, another teacher, an archived class, one class of several not allowed (nothing written), a replayed create, notice recipients (active members only) and no notice for a draft.
