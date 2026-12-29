package io.trellis.identity.api.dto;

/** Bounds of what a person may send as feedback. */
public final class FeedbackLimits {
  public static final int MESSAGE_MAX_LENGTH = 2000;
  public static final int PAGE_PATH_MAX_LENGTH = 500;
  // The raw value may still carry a query and a fragment, which are dropped before it is bounded.
  public static final int RAW_PAGE_PATH_MAX_LENGTH = 2048;
  public static final int UI_LANGUAGE_MAX_LENGTH = 16;

  /** A language tag such as {@code vi}, {@code en-US} or {@code zh-Hant}. */
  public static final String UI_LANGUAGE_PATTERN = "^[a-z]{2,3}(-[A-Za-z0-9]{2,8})?$";

  public static final int SEARCH_MAX_LENGTH = 200;

  private FeedbackLimits() {}
}
