# Centralized exception and precondition messages (backend)

Jira: [TL-169 — [IAM] Instructor Preview as Student — safe learner view switching](https://tama-nguyen.atlassian.net/browse/TL-169)

Status: **proposed, 2026-12-14**. Owner decision: carried on the TL-169 branch and PR
(`feat/TL-169-audience-preview`, trellis-backend PR #16) although most sites predate TL-169; scope is
**trellis-backend Java main sources only**.

## Problem

The owner rejected literal messages such as:

```java
Objects.requireNonNull(role, "role");
throw new IllegalArgumentException("role must not be blank");
throw new IllegalArgumentException("NONE is the absence of a relationship, not a role");
```

Measured on `feat/TL-169-audience-preview` (`src/main` only): **104** exception constructors with a
string literal (57 `IllegalArgumentException`, 34 `IllegalStateException`, the rest framework
exceptions such as `BadCredentialsException`, GraphQL coercing exceptions, `DuplicateKeyException`),
**80** `Objects.requireNonNull(x, "...")`, and **3** `TrellisException`-family constructors with a
literal detail. By module: learning-content 57, common 39, platform 35, identity 23, app 11,
notification 10, platform (events package) 7, platform (web package) 5. About 40 sites repeat the same few sentences
("must not be blank", "must be positive", "is required", "is unavailable"), worded differently each time.

## Rule (added to AGENTS.md "No magic strings")

Exception messages, precondition messages and the field labels inside them are not written inline.
They come from one catalogue per module, and the recurring sentences come from one shared catalogue in
`trellis-common`. Log text stays exempt (AGENTS.md), as do tests, generated code and the catalogue
files themselves.

## Design

1. **Shared templates and checks, `trellis-common` (framework-free).**
   - `io.trellis.common.error.CommonMessages`: `final` class, private constructor, `String` templates
     for the recurring sentences, e.g. `MUST_NOT_BE_NULL = "%s must not be null"`,
     `MUST_NOT_BE_BLANK`, `MUST_BE_POSITIVE`, `MUST_NOT_BE_NEGATIVE`, `ALGORITHM_UNAVAILABLE`,
     `NOT_CANONICAL = "Not a canonical %s: %s"`. Only sentences used by two or more sites go here.
   - `io.trellis.common.validation.Checks`: static helpers that throw with those templates:
     `notNull(value, label)`, `notBlank(value, label)`, `positive(value, label)`,
     `nonNegative(value, label)`, `state(condition, message)`. They return the value so a record
     compact constructor stays one line per component. They replace `Objects.requireNonNull(x, "x")`
     and the hand-written blank/positive checks. Keep the exception types callers see today
     (`NullPointerException` for null, `IllegalArgumentException` for invalid values,
     `IllegalStateException` for state), so behaviour and existing tests do not change.
2. **One catalogue per module** for messages only that module uses, plus the field labels passed
   to `Checks`:
   - business modules: `io.trellis.<module>.api.error.<Module>Messages` (beside `<Module>Errors`;
     reachable from domain, application, infrastructure and web without breaking ArchUnit);
   - platform modules and common: `<module base package>.error.<Module>Messages`
     (`io.trellis.platform.error.PlatformMessages`, `io.trellis.platform.events.error.EventsMessages`,
     `io.trellis.platform.web.error.WebMessages`, `io.trellis.common.error.CommonMessages` doubles as
     common's catalogue), `io.trellis.app.error.AppMessages` for trellis-app.
   - Structure: nested static classes by concern only when a catalogue passes ~30 constants
     (`CourseMessages.Fields`, `CourseMessages.Invariants`); otherwise flat. Names say what is wrong,
     e.g. `ROLE_NONE_IS_NOT_A_ROLE`, not `MSG_1`.
3. **`TrellisException` details** keep being built in the module's `<Module>Errors` factories (already
   the single place per code); the 3 literal call sites move into factories or use the catalogue.
4. **Dynamic values** are passed as format arguments (`template.formatted(label, value)`); never
   concatenate request data into a message that becomes a problem `detail` (existing rule).
5. **Regression guard**: a guardrail test in trellis-app (next to `PersistenceGuardrailTest`) that
   scans `src/main` Java sources and fails on a string literal as the message argument of an
   exception constructor or `requireNonNull`, excluding `*Messages`, `*Errors`, log calls and generated
   code. This is a platform guardrail (allowed by decision T5), not a feature test.

Applied to the owner's example:

```java
public record ResourceRoleRelationship(String role, ResourceRelationship relationship) {
  public ResourceRoleRelationship {
    Checks.notBlank(role, PlatformMessages.Fields.ROLE);
    Checks.notNull(relationship, PlatformMessages.Fields.RELATIONSHIP);
    if (relationship == ResourceRelationship.NONE) {
      throw new IllegalArgumentException(PlatformMessages.RELATIONSHIP_NONE_IS_NOT_A_ROLE);
    }
  }
}
```

## Phases (each one commit on the TL-169 branch, compiles, `./gradlew build` green)

| Phase | Content | Done when |
| --- | --- | --- |
| M1 | `CommonMessages`, `Checks`, AGENTS.md rule text, this plan + README row; migrate `trellis-common` | common has no literal messages; its tests pass |
| M2 | platform (including events and web packages) catalogues and migration (includes TL-169's `ResourceRoleRelationship`, `ResourceGrantWriter` messages) | same for the three package areas now in one platform module; `ArchitectureTest` green |
| M3 | identity, notification, learning-content, app catalogues and migration | same for the four modules |
| M4 | guardrail test; final sweep with the grep below returns only allowed sites | guardrail passes; build green |

Commits follow the owner's size rule (one theme, about 5–20 files); split M3 by module if larger.

Verification after each phase: `./gradlew spotlessApply`, targeted module tests, then
`./gradlew build`. Final sweep:

```bash
git grep -nE 'new [A-Za-z]*(Exception|Error)\("|requireNonNull\([^,]+, "' -- '*/src/main/**.java'
```

## Out of scope

trellis-web and trellis-ai (owner decision); log messages; test sources; wording changes to
`ErrorCode` titles or API problem details (client-visible text stays byte-identical, so no breaking
change and no contract regeneration).
