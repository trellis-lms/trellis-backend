package io.trellis.identity.domain.user;

import java.time.Instant;

/**
 * User plus adaptive password hash, loaded only by the login use cases. The change time moves when
 * the password does and not when the same password is rehashed.
 */
public record UserCredentials(User user, String passwordHash, Instant passwordChangedAt) {}
