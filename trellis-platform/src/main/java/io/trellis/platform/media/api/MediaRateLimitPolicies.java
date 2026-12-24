package io.trellis.platform.media.api;

/** Names of the rate-limit policies of stored pictures. */
public final class MediaRateLimitPolicies {
  /** Upload requests, per signed-in actor. */
  public static final String UPLOAD = "media.upload";

  private MediaRateLimitPolicies() {}
}
