package io.trellis.identity.application.view;

import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import java.time.Instant;
import java.util.List;

/**
 * An account with its security summary. It carries no credential and no token hash.
 *
 * @param lastSignInAt the start of the newest session ever opened, null when none was
 * @param activeSessionCount live sessions that can still refresh
 * @param globalRoles names of the unexpired roles granted at the global scope, sorted
 * @param emergencyAccount a recovery account, which administrators cannot act on
 */
public record AdminUserDetail(
    Long id,
    UserType type,
    String email,
    String displayName,
    UserStatus status,
    Instant emailVerifiedAt,
    Instant createdAt,
    Instant updatedAt,
    Instant lastSignInAt,
    long activeSessionCount,
    List<String> globalRoles,
    boolean emergencyAccount) {}
