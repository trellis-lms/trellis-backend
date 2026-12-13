package io.trellis.identity.application.view;

import io.trellis.common.context.Actor;

/**
 * A session opened or rotated by a use case: the tokens for the client plus the account and session
 * the audit aspects record. Controllers return only {@link #tokens()}.
 */
public record IssuedSession(Actor actor, Long sessionId, AuthTokens tokens) {

  /** Leaves the raw tokens out of any log line that prints the result. */
  @Override
  public String toString() {
    return "IssuedSession[actor=" + actor.id() + ", sessionId=" + sessionId + "]";
  }
}
