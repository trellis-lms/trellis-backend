# 0020. Add trellis-classroom as a separate business module

- Status: accepted
- Date: 2026-12-23

## Context

Teachers group students into classes: a teacher creates a class, hands out invite codes, sees the
roster and removes students; a student joins with a code. Exam rounds (TL-189), video assignments
(TL-197), per-student figures (TL-190) and both home pages read the roster. [Decision
T26](../guide/new-module.md) makes "add a feature to the existing module" the default and asks five
questions before a new module is allowed. The owner chose a module (roadmap question 1); this ADR
answers the five questions for `trellis-classroom`.

## Decision

Create the business module `:trellis-classroom` (package `io.trellis.classroom`, one feature
`teachingclass`), depending on `:trellis-common`, `:trellis-platform`, the identity `api`
(`UserDisplayNames`) and the notification `api` (the `notification.inbox-delivery.requested` payload).

### The five questions of T26

1. **What does it own that another module should not?** Classes, their members and invite codes.
   Their lifecycle (create, invite, join, remove, archive, restore) belongs to no exam and no video:
   one class receives many rounds and many video assignments, and the roster outlives both. Joining
   is a security boundary of its own (single-use codes, rate limits, one answer for every bad code).
2. **Public `api/` and who uses it.** `ClassRoster` (active members of many classes, active classes
   of many students, owner and archived state of many classes; one query each) for assessment,
   learning-content and the home pages; `ClassArchiveBlockers`, which those modules implement so
   open work keeps a class from being archived; the `class` scope type for grants.
3. **What goes wrong with a plain package?** In assessment, a video assignment would depend on the
   exam module to find its students; in learning-content, rounds would. Either way one feature family
   would sit inside a module whose lifecycle it does not share, and only a module boundary is
   enforced by ArchUnit.
4. **Cycle or cross-module use cases?** No cycle. Classroom depends on identity and notification
   `api/` only; assessment and learning-content will depend on classroom `api/`, never the reverse.
   Archive blockers invert the one dependency that would otherwise point back: classroom asks
   implementations of its own interface.
5. **Is the cost worth it?** Yes: one build file, one auto-configuration and one changelog section,
   against a roster that four later tickets read.

### Decisions that follow

- **Single-use invite codes**, 6 characters from an alphabet without look-alikes, 7 days, revocable
  (owner decision 2026-12-23), instead of one rotatable class code.
- **One answer for every bad code**: unknown, used by someone else, expired, revoked, of an archived
  class or of the caller's own class all give the same 404, so a code never reveals that a class
  exists.
- **Joining does not change the class version**, so a student joining never breaks a teacher's open
  edit; only edit, archive and restore do.
- **Lock order**: the class row, then an invite or member row. Commands that must not overlap an
  archive take the class row `FOR SHARE`; archive and restore take it `FOR UPDATE`. A code made during
  an archive is therefore either revoked by it or refused, never brought back by a restore.
- **The join notice** is the existing `notification.inbox-delivery.requested` v1 event appended in the
  join transaction, with the invite id as dedupe key; the module adds no event schema and no consumer.
- **No foreign keys** (ADR 0004); Long ids from column-owned sequences.
