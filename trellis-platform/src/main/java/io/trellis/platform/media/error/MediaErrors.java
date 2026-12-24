package io.trellis.platform.media.error;

import io.trellis.common.error.NotFoundException;
import io.trellis.common.error.TrellisException;
import io.trellis.common.error.ValidationException;
import io.trellis.common.validation.Violation;
import java.util.List;

/** Exceptions of the media feature, so every entry point reports the same code and wording. */
public final class MediaErrors {
  /** Violation code of a ref that names no usable picture. */
  public static final String UNKNOWN_PICTURE = "UNKNOWN_PICTURE";

  private MediaErrors() {}

  public static NotFoundException notFound(final String id) {
    return new NotFoundException(
        MediaErrorCode.MEDIA_NOT_FOUND, MediaMessages.MEDIA_NOT_FOUND.formatted(id));
  }

  public static ValidationException refNotFound(final String ref) {
    return new ValidationException(
        MediaErrorCode.MEDIA_REF_NOT_FOUND,
        List.of(
            new Violation(
                MediaMessages.Fields.MEDIA,
                UNKNOWN_PICTURE,
                MediaMessages.MEDIA_REF_NOT_FOUND.formatted(ref))));
  }

  public static TrellisException tooLarge(final long maxBytes) {
    return new TrellisException(
        MediaErrorCode.MEDIA_TOO_LARGE, MediaMessages.MEDIA_TOO_LARGE.formatted(maxBytes));
  }

  public static TrellisException typeNotAllowed() {
    return new TrellisException(
        MediaErrorCode.MEDIA_TYPE_NOT_ALLOWED, MediaMessages.MEDIA_TYPE_NOT_ALLOWED);
  }

  public static MediaRejectedException rejectedTooLarge(final long maxBytes) {
    return new MediaRejectedException(
        MediaErrorCode.MEDIA_TOO_LARGE, MediaMessages.MEDIA_TOO_LARGE.formatted(maxBytes));
  }

  public static MediaRejectedException rejectedType() {
    return new MediaRejectedException(
        MediaErrorCode.MEDIA_TYPE_NOT_ALLOWED, MediaMessages.MEDIA_TYPE_NOT_ALLOWED);
  }

  public static TrellisException uploadIncomplete(final String id) {
    return new TrellisException(
        MediaErrorCode.MEDIA_UPLOAD_INCOMPLETE,
        MediaMessages.MEDIA_UPLOAD_INCOMPLETE.formatted(id));
  }

  public static TrellisException storageUnavailable(final Throwable cause) {
    return new TrellisException(
        MediaErrorCode.MEDIA_STORAGE_UNAVAILABLE, MediaMessages.MEDIA_STORAGE_UNAVAILABLE, cause);
  }

  public static TrellisException ownerRequired() {
    return new TrellisException(MediaErrorCode.MEDIA_OWNER_REQUIRED, MediaMessages.OWNER_REQUIRED);
  }
}
