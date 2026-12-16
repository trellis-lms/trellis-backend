package io.trellis.assessment.api.error;

import io.trellis.common.error.ErrorCategory;
import io.trellis.common.error.ErrorCode;

/** Error codes of the Assessment module; part of the API contract (clients branch on them). */
public enum AssessmentErrorCode implements ErrorCode {
  /** Missing, or owned by someone else (both answer the same, so existence is never confirmed). */
  ITEM_SET_NOT_FOUND(ErrorCategory.NOT_FOUND, "Item set not found"),
  /** The item is not in that item set. */
  ITEM_NOT_FOUND(ErrorCategory.NOT_FOUND, "Item not found"),
  /** If-Match does not name the current version: someone else changed the item set or the item. */
  ITEM_SET_VERSION_MISMATCH(
      ErrorCategory.PRECONDITION_FAILED, "Item set or item was changed by someone else"),
  /** If-Match is not a version ETag of this API. */
  ITEM_SET_INVALID_PRECONDITION(
      ErrorCategory.VALIDATION, "If-Match must be an ETag returned by this API"),
  /** The item set already holds the largest number of items it may. */
  ITEM_SET_FULL(ErrorCategory.CONFLICT, "Item set holds the most items it may"),
  /** The caller is not a user or service with an account, so there is nobody to own the set. */
  ITEM_SET_OWNER_REQUIRED(ErrorCategory.FORBIDDEN, "Only a signed-in account can own an item set");

  private final ErrorCategory category;
  private final String title;

  AssessmentErrorCode(final ErrorCategory category, final String title) {
    this.category = category;
    this.title = title;
  }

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
