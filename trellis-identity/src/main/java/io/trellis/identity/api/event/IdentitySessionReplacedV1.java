package io.trellis.identity.api.event;

import io.trellis.common.context.IdentityOrigin;
import java.time.Instant;

/**
 * Payload of {@code identity.session.replaced} v1. Must match {@code
 * contracts/events/identity.session.replaced/v1.schema.json} field for field; change the schema
 * first, and make a breaking change a new version.
 */
public record IdentitySessionReplacedV1(
    String principalId,
    String replacedSessionKey,
    String newSessionKey,
    IdentityOrigin identityOrigin,
    Instant replacedAt) {
  public static final String EVENT_TYPE = "identity.session.replaced";
  public static final int EVENT_VERSION = 1;
}
