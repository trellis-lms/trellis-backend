package io.trellis.identity.web.rest.dto.useradmin;

import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** One account in the administrator's user list. */
public record AdminUserView(
    @NotNull String id,
    @NotNull UserType type,
    String email,
    @NotNull String displayName,
    @NotNull UserStatus status,
    Instant emailVerifiedAt,
    @NotNull Instant createdAt) {}
