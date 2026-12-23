package io.trellis.identity.domain.session;

import io.trellis.identity.domain.user.User;
import java.time.Instant;

/**
 * A live native session found through its access token: who it belongs to and which login it is, so
 * a request can be tied to the login that made it, and until when the token is good.
 */
public record ActiveAccessSession(User user, Long sessionId, Instant accessExpiresAt) {}
