package io.trellis.identity.application.support;

/** What presenting the refresh token a session rotated away from means. */
public enum RotatedRefreshTokenUse {
  /** A sibling tab lost the race; it should re-read the stored tokens. */
  SUPERSEDED,
  /** Reuse after the grace window: treated as theft, the session ends. */
  REPLAY,
  /** No grace applies: an ordinary invalid token. */
  INVALID
}
