package io.trellis.learningcontent.api.error;

import io.trellis.common.error.ErrorCategory;
import io.trellis.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;

/** Error codes of review; part of the API contract (clients branch on them). */
@RequiredArgsConstructor
public enum ReviewErrorCode implements ErrorCode {
  /** Unknown, malformed or another learner's card (all alike). */
  REVIEW_CARD_NOT_FOUND(ErrorCategory.NOT_FOUND, "Review card not found"),
  /** Unknown sentence of the card. */
  REVIEW_SOURCE_NOT_FOUND(ErrorCategory.NOT_FOUND, "Review card sentence not found"),
  /** No answer of the caller with this id. */
  REVIEW_ANSWER_NOT_FOUND(ErrorCategory.NOT_FOUND, "Review answer not found"),
  /**
   * The card moved since it was shown (answered on another device, edited, suspended); the problem
   * carries its current {@code version}.
   */
  REVIEW_CARD_CHANGED(ErrorCategory.CONFLICT, "Review card was changed elsewhere"),
  /** The answer id was already used for another card or rating. */
  REVIEW_ANSWER_ID_REUSED(ErrorCategory.CONFLICT, "Review answer id was already used"),
  /** Only the newest answer can be undone, once, while its card has not moved since. */
  REVIEW_UNDO_REFUSED(ErrorCategory.CONFLICT, "Review answer can no longer be undone"),
  /** The sentence would be made a card again by practice, so it stays. */
  REVIEW_SENTENCE_KEPT(ErrorCategory.CONFLICT, "Sentence card stays"),
  /** If-Match does not name the card's current version. */
  REVIEW_CARD_VERSION_MISMATCH(
      ErrorCategory.PRECONDITION_FAILED, "Review card was changed by someone else"),
  /** If-Match does not name the settings' current version. */
  REVIEW_SETTINGS_VERSION_MISMATCH(
      ErrorCategory.PRECONDITION_FAILED, "Review settings were changed by someone else"),
  /** If-Match is not a version ETag of this API. */
  REVIEW_INVALID_PRECONDITION(
      ErrorCategory.VALIDATION, "If-Match must be an ETag returned by this API");

  private final ErrorCategory category;
  private final String title;

  @Override
  public String code() {
    return name();
  }

  @Override
  public ErrorCategory category() {
    return category;
  }

  @Override
  public String title() {
    return title;
  }
}
