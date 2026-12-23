package io.trellis.learningcontent.domain.video.value;

/** Size limits of what a video carries, shared by the transcript worker and the learner library. */
public final class VideoLimits {
  public static final long MAX_TIMELINE_MS = 24L * 60 * 60 * 1000;
  public static final int MAX_TITLE = 500;
  public static final int MAX_CHANNEL = 300;

  private VideoLimits() {}

  /** $100 a day, in millionths of a dollar. */
  public static final long MAX_CAPTION_COST_CAP_MICROS = 100_000_000L;

  public static final int MAX_CAPTION_CALL_CAP = 10_000;

  public static final int MIN_PROVIDER_KEY = 16;
  public static final int MAX_PROVIDER_KEY = 200;
}
