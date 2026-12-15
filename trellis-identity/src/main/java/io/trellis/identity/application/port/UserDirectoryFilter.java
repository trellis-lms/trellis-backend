package io.trellis.identity.application.port;

import io.trellis.identity.domain.user.UserStatus;
import io.trellis.identity.domain.user.UserType;

/**
 * Optional filters of the administrator's user list.
 *
 * @param prefix case-insensitive start of the email or the display name, as the client typed it
 */
public record UserDirectoryFilter(String prefix, UserStatus status, UserType type) {}
