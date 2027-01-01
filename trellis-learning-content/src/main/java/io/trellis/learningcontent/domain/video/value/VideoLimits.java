package io.trellis.learningcontent.domain.video.value;

import java.time.Duration;

/** Size limits of what a video carries, shared by the transcript worker and the learner library. */
public final class VideoLimits {
  /** The most new transcripts an admin can allow one person a day. */
  public static final int MAX_DAILY_TRANSCRIPT_REQUESTS = 10_000;

  public static final int MAX_DAILY_TRANSLATION_REQUESTS_PER_USER = 10_000;
  public static final int MAX_DAILY_TRANSLATION_REQUESTS_TOTAL = 100_000;
  public static final int MAX_TRANSLATED_TRANSCRIPT_CHARS = 1_000_000;
  public static final long MAX_MONTHLY_TRANSLATION_CHARACTERS = 100_000_000L;

  public static final long MAX_TIMELINE_MS = 24L * 60 * 60 * 1000;
  public static final int MAX_TITLE = 500;
  public static final int MAX_CHANNEL = 300;

  /** $100 a day, in millionths of a dollar. */
  public static final long MAX_CAPTION_COST_CAP_MICROS = 100_000_000L;

  public static final int MAX_CAPTION_CALL_CAP = 10_000;

  public static final int MIN_PROVIDER_KEY = 16;
  public static final int MAX_PROVIDER_KEY = 200;

  public static final Duration CAPTION_RESERVATION_RETENTION = Duration.ofDays(30);
  public static final Duration MAX_CAPTION_REST = Duration.ofHours(24);
  public static final long MAX_CALL_COST_MICROS = 10_000_000L;

  private VideoLimits() {}
}
