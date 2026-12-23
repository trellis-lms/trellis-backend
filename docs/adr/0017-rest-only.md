# 0017. Serve every API over REST and remove GraphQL

- Status: accepted
- Date: 2026-12-23
- Supersedes: the GraphQL part of decision T12, and the parts of [0008](0008-publish-contract-packages.md)
  and [0014](0014-single-platform-module.md) that mention a GraphQL schema or edge

## Context

Decision T12 split the API in two: REST for commands and ordinary reads, GraphQL for composed UI reads. In
practice exactly one screen used GraphQL, the administrator's notice detail with its publication statistics,
and it composes two values that two small REST reads deliver. The price was a whole second transport: its own
security context, error mapping, cost quota, preview guard, schema files, exported contract, code generator,
published types and tests. Each cross-cutting rule had to be built and kept twice.

## Decision

REST is the only API transport. `/api/graphql`, Spring for GraphQL, the schema contract and its generated
types are removed. The detail screen reads `GET /api/notifications/{code}` and
`GET /api/notifications/{code}/stats`. The application use cases, permissions and visibility rules are
unchanged.

Reconsider when several screens each need data from many resources with different field selections, so that
purpose-built REST reads multiply or over-fetching is measured to hurt, or when an external client must choose
its own shape. That needs a new ADR that also says who owns the second transport's security, limits and
contract.

## Consequences

- One error model, one rate-limit model, one contract to export, generate and publish.
- A screen may need more than one request. A list that needs a value per row gets it from one batched query
  behind a REST read, never one request per row.
- Breaking: the web must move to REST before or together with the backend
  ([breaking changes](../how/breaking-changes.md)).
