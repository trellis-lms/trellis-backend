package io.trellis.platform.media.error;

import io.trellis.common.error.ErrorCategory;
import io.trellis.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;

/** Error codes of stored pictures; part of the API contract (clients branch on them). */
@RequiredArgsConstructor
public enum MediaErrorCode implements ErrorCode {
  /**
   * Missing, not ready, or someone else's: all answer the same, so existence is never confirmed.
   */
  MEDIA_NOT_FOUND(ErrorCategory.NOT_FOUND, "Picture not found"),
  /** Content names a picture its author cannot use; the save is refused as a whole. */
  MEDIA_REF_NOT_FOUND(ErrorCategory.UNPROCESSABLE_ENTITY, "Picture not found"),
  MEDIA_TOO_LARGE(ErrorCategory.PAYLOAD_TOO_LARGE, "The picture is too large"),
  MEDIA_TYPE_NOT_ALLOWED(ErrorCategory.UNPROCESSABLE_ENTITY, "This kind of file is not accepted"),
  /** The confirmation came before the bytes reached storage; upload again and confirm. */
  MEDIA_UPLOAD_INCOMPLETE(ErrorCategory.UNPROCESSABLE_ENTITY, "The picture was not uploaded"),
  MEDIA_STORAGE_UNAVAILABLE(ErrorCategory.UNAVAILABLE, "Picture storage is unavailable"),
  MEDIA_OWNER_REQUIRED(ErrorCategory.FORBIDDEN, "Only a signed-in account can own pictures");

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
