package io.trellis.learningcontent.application.video.usecase.captionsource;

/** One keyset page of the history. */
public record CaptionChangesRequest(int first, String after) {
  public static final int DEFAULT_FIRST = 20;
  public static final int MAX_FIRST = 100;

  public CaptionChangesRequest {
    first = Math.clamp(first, 1, MAX_FIRST);
  }
}
