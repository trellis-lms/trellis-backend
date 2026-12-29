package io.trellis.identity.domain.user;

import java.time.Instant;

/**
 * User plus adaptive password hash, loaded only by the login use cases. The change time moves when
 * the password does and not when the same password is rehashed. {@code mustChange} marks a password
 * somebody else chose, which opens no session.
 */
public record UserCredentials(
    User user, String passwordHash, Instant passwordChangedAt, boolean mustChange) {}
