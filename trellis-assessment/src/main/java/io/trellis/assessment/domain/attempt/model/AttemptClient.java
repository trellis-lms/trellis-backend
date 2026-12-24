package io.trellis.assessment.domain.attempt.model;

/** Where a student's request came from. */
public record AttemptClient(String address, String userAgent) {
  private static final int MAX_USER_AGENT = 512;

  public static final AttemptClient NONE = new AttemptClient(null, null);

  public AttemptClient {
    userAgent =
        userAgent == null || userAgent.length() <= MAX_USER_AGENT
            ? userAgent
            : userAgent.substring(0, MAX_USER_AGENT);
  }
}
