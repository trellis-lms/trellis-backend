# 0019 - Provider secrets are stored in the database, sealed by a shared key ring

Status: accepted, 2026-12-23

## Context

An admin connects the paying caption accounts on a screen, and the worker must use a new key within
a minute without a restart. Deployment secrets cannot do that. The platform already had two AES-GCM
ciphers, one for queued identity mail and one for answer keys (ADR 0018), and a third use was coming.

## Decision

- `AesGcmKeyRing` in `trellis-platform` is the one AES-256-GCM implementation. The active key seals,
  any listed key opens. The caller supplies the authenticated data, so each use keeps its own stored
  format: identity mail and answer keys written before this change open unchanged.
- Each use has its own keys. A leaked answer key ring does not open provider keys.
- Provider keys are stored sealed, bound to the key id, the provider and the row, so a value copied
  to another row does not open. They are write-only for people: the admin screen reads the last four
  characters. Only the worker reads the key, with `Cache-Control: no-store`.
- Reading the keys back is a service-only permission (`ServiceOnlyPermissions`). It is enforced where
  permissions are resolved: a role that carries it contributes nothing to a person, whether it comes
  from a stored grant or from the identity provider's token, so an administrator who may grant roles
  still cannot read a key. Granting such a role to a person is also refused, for a clear error, and
  the migration deletes the grants people already held. A person is what `users.type` says: a native
  service account authenticates as a user actor and keeps the role.
- `prod` has no default key and does not start without one.

## Consequences

- Losing the ring loses the stored keys; an admin types them in again.
- Rotation is adding a key and making it active. The old one stays listed while rows use it.
- A database dump alone does not reveal a provider key; a dump together with the deployment's ring
  does.
