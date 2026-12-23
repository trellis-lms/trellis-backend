# 0014. Keep Spring infrastructure in a single platform module

- Status: accepted; its GraphQL edge statements superseded by [0017](0017-rest-only.md)
- Date: 2026-12-15
- Supersedes: the platform module/classpath split in decisions T18/T19 and the module placement/classpath statements in [ADR 0004](0004-persistence-jpa.md); persistence rules are unchanged.

## Context

Business modules use the framework-free common contracts together with platform persistence,
security, events and HTTP infrastructure. All depend on the same four infrastructure modules;
`trellis-app` is the only deployable. The three Spring modules therefore add build files and
repeated dependencies without separating a deployed classpath. Identity also consumes event
infrastructure for session replacement. There is no separately shipped Kafka-only consumer.

## Decision

Merge `:trellis-platform-events` and `:trellis-platform-web` into `:trellis-platform`, keeping
all sources under `trellis-platform/`. Keep `io.trellis.platform.events` and
`io.trellis.platform.web`, class/bean names and configuration keys unchanged. Merge each shared
META-INF resource without duplicate entries. Kafka remains an API dependency, as do the other
previous API dependencies; implementation and test dependencies are retained.

Keep `trellis-common` separate and unchanged. Domain and public contract code can depend on its
framework-free types without importing Spring, Jackson, Kafka or servlet classes. ArchUnit
continues enforcing this boundary and independence of infrastructure packages from HTTP types.

Servlet-only auto-configurations stay conditional on a servlet web application. A setup job or
non-web consumer may carry servlet and Kafka libraries but must not instantiate HTTP filters,
security filter chains, request resolvers or GraphQL HTTP interceptors.

## Consequences

There is one platform build file, dependency edge and merged auto-configuration imports file.
Module-copying users must replace dependencies on the removed Gradle paths with
`:trellis-platform`; Java imports remain valid. No database or wire-contract migration is needed.

The platform artifact now brings Kafka, servlet and GraphQL dependencies to every consumer.
Conditional bean creation is a runtime boundary, not a smaller classpath. Split it again when a
second deployable must not carry Kafka or servlet dependencies, based on that deployable's actual
classpath needs. Until then packages and conditional wiring provide the necessary separation.
