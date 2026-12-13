package io.trellis.identity.web.rest.dto.authorization;

import io.trellis.platform.security.authz.GrantSubjectType;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** Operator view of one stored role grant. */
public record RoleGrantView(
    @NotNull long id,
    @NotNull GrantSubjectType subjectType,
    @NotNull String subjectId,
    @NotNull String role,
    @NotNull String scopeType,
    @NotNull String scopeId,
    @NotNull Instant grantedAt,
    @NotNull String grantedBy,
    Instant expiresAt) {}
