package io.trellis.identity.application.support;

import java.time.Duration;

/** Bounds of one account link request (ADR 0025). */
public final class OAuthLinkPolicy {
  public static final Duration TTL = Duration.ofMinutes(10);
  public static final int MAX_ATTEMPTS = 5;

  private OAuthLinkPolicy() {}
}
