package io.trellis.identity.domain.session;

import io.trellis.identity.domain.user.User;

/**
 * A session that ended while one of its access tokens is still unexpired; tells bearer
 * authentication why the token stopped working.
 */
public record EndedAccessSession(User user, SessionEndReason endReason) {}
