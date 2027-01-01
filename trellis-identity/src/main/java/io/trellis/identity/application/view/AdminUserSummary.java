package io.trellis.identity.application.view;

import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import java.time.Instant;

/** One row of the administrator's user list. */
public record AdminUserSummary(
    Long id,
    UserType type,
    String email,
    String displayName,
    UserStatus status,
    Instant emailVerifiedAt,
    Instant createdAt,
    AccountProtection protection) {}
