package io.trellis.learningcontent.api.security;

/**
 * Rate-limit policy ids of the video endpoints. Every policy is keyed by the authenticated actor
 * ({@code VideoRateLimitConfiguration}); the endpoints are not anonymous.
 */
public final class VideoRateLimitPolicies {
  private VideoRateLimitPolicies() {}

  /** Transcript requests, per signed-in actor. */
  public static final String REQUEST = "video-transcript-request";

  /** Translation uploads, per signed-in actor. */
  public static final String TRANSLATE = "video-transcript-translation";

  /** Server translation requests, per signed-in actor. */
  public static final String TRANSLATION_REQUEST = "video-transcript-translation-request";

  /** Practice answers, per signed-in actor. */
  public static final String PRACTICE_ANSWER = "video-practice-answer";
}
