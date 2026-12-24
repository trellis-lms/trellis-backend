package io.trellis.identity.application.port;

import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;
import java.time.Instant;

/**
 * Optional filters of the administrator's user list; a null field does not filter. Ranges are
 * inclusive.
 *
 * @param prefix case-insensitive start of the email or the display name, as the client typed it
 * @param roleId a system role the account holds globally through an unexpired grant
 * @param neverSignedIn only accounts with no session in the history
 */
public record UserDirectoryFilter(
    String prefix,
    UserStatus status,
    UserType type,
    Long roleId,
    Instant createdFrom,
    Instant createdTo,
    Instant lastSignInFrom,
    Instant lastSignInTo,
    boolean neverSignedIn) {}
