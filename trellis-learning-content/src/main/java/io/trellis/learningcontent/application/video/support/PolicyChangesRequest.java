package io.trellis.learningcontent.application.video.support;

/** One keyset page of a settings history. */
public record PolicyChangesRequest(int first, String after) {
  public static final int DEFAULT_FIRST = 20;
  public static final int MAX_FIRST = 100;

  public PolicyChangesRequest {
    first = Math.clamp(first, 1, MAX_FIRST);
  }
}
