package io.trellis.identity.application.usecase.authorization;

import io.trellis.platform.security.authz.GrantSubjectType;

/** The operator's grant-list filters as they arrive on the wire; the subject id is still text. */
public record RoleGrantQuery(
    GrantSubjectType subjectType,
    String subjectId,
    String role,
    String scopeType,
    String scopeId) {}
