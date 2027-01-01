package io.trellis.identity.web.rest.dto.useradmin;

import io.trellis.identity.application.view.AccountProtection;
import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

/**
 * An account with its security summary. {@code lastSignInAt} is null for an account that never
 * signed in; {@code globalRoles} are the names of its unexpired global role grants; {@code
 * emergencyAccount} marks a recovery account that administrators cannot act on; {@code protection}
 * says why it cannot be deleted; {@code emailManagedExternally} that an identity provider owns the
 * address.
 */
public record AdminUserDetailView(
    @NotNull String id,
    @NotNull UserType type,
    String email,
    @NotNull String displayName,
    @NotNull UserStatus status,
    Instant emailVerifiedAt,
    @NotNull Instant createdAt,
    @NotNull Instant updatedAt,
    Instant lastSignInAt,
    @NotNull long activeSessionCount,
    @NotNull List<String> globalRoles,
    @NotNull boolean emergencyAccount,
    AccountProtection protection,
    @NotNull boolean emailManagedExternally) {}
