package io.trellis.identity.domain.action;

import io.trellis.identity.domain.user.User;

/**
 * Locked one-time action token joined to its user. {@code newEmail} is set on a verification link
 * that proves a new address for the account, and null on every other token.
 */
public record UserActionToken(Long id, User user, UserActionType type, String newEmail) {}
