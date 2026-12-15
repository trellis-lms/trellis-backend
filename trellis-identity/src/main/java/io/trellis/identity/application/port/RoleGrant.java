package io.trellis.identity.application.port;

import io.trellis.common.security.ResourceScope;
import io.trellis.platform.security.authz.GrantSubjectType;
import java.time.Instant;

/**
 * A role held by one user or service over one scope. {@code subjectType} is read from the holder's
 * {@code users.type}, never stored on the grant.
 */
public record RoleGrant(
    long id,
    GrantSubjectType subjectType,
    Long userId,
    String role,
    ResourceScope scope,
    Instant grantedAt,
    String grantedBy,
    Instant expiresAt) {}
