package io.trellis.identity.domain.session;

import io.trellis.identity.domain.user.User;

/**
 * A live native session found through its access token: who it belongs to and which login it is, so
 * a request can be tied to the login that made it.
 */
public record ActiveAccessSession(User user, Long sessionId) {}
