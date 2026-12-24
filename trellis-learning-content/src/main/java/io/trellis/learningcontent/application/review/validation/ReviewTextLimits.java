package io.trellis.learningcontent.application.review.validation;

/** The column sizes of review cards, which every validator checks before a write. */
public final class ReviewTextLimits {
  public static final int SURFACE = 1_000;
  public static final int MEANING = 1_000;
  public static final int NOTE = 2_000;
  public static final int SENTENCE = 1_000;
  public static final int VIDEO_TITLE = 300;
  public static final int PRONUNCIATION_ITEMS = 10;
  public static final int PRONUNCIATION_ITEM = 200;
  public static final int MAX_CARDS_PER_ACTION = 200;

  private ReviewTextLimits() {}
}
