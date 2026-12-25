package io.trellis.learningcontent.api.dto;

/**
 * How long a video is, in three steps derived from its duration when read, so moving a limit needs
 * no data change.
 */
public enum LengthBand {
  SHORT,
  MEDIUM,
  LONG;

  /** Below this many seconds a video is short. */
  public static final int MEDIUM_FROM_SECONDS = 240;

  /** From this many seconds a video is long. */
  public static final int LONG_FROM_SECONDS = 1_200;

  public static LengthBand of(final int seconds) {
    if (seconds < MEDIUM_FROM_SECONDS) {
      return SHORT;
    }
    return seconds < LONG_FROM_SECONDS ? MEDIUM : LONG;
  }
}
