package io.trellis.identity.application.port;

import io.trellis.platform.security.authz.GrantSubjectType;

/** Optional filters for the operator grant list. */
public record RoleGrantFilter(
    GrantSubjectType subjectType,
    String subjectId,
    String role,
    String scopeType,
    String scopeId) {}
