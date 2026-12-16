package io.trellis.assessment.api.error;

import io.trellis.common.error.ConflictException;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.error.TrellisException;

/** Exceptions of the Assessment module, so every entry point reports the same code and wording. */
public final class AssessmentErrors {
  private AssessmentErrors() {}

  /** Missing or not owned by the caller: both answer the same 404, never 403. */
  public static NotFoundException itemSetNotFound(final String id) {
    return new NotFoundException(
        AssessmentErrorCode.ITEM_SET_NOT_FOUND,
        AssessmentMessages.ITEM_SET_NOT_FOUND.formatted(id));
  }

  public static NotFoundException itemNotFound(final String itemSetId, final String itemId) {
    return new NotFoundException(
        AssessmentErrorCode.ITEM_NOT_FOUND,
        AssessmentMessages.ITEM_NOT_FOUND.formatted(itemId, itemSetId));
  }

  public static TrellisException itemSetVersionMismatch(
      final String id, final long currentVersion, final long expectedVersion) {
    return new TrellisException(
        AssessmentErrorCode.ITEM_SET_VERSION_MISMATCH,
        AssessmentMessages.ITEM_SET_VERSION_CONFLICT.formatted(
            id, currentVersion, expectedVersion));
  }

  public static TrellisException itemVersionMismatch(
      final String id, final long currentVersion, final long expectedVersion) {
    return new TrellisException(
        AssessmentErrorCode.ITEM_SET_VERSION_MISMATCH,
        AssessmentMessages.ITEM_VERSION_CONFLICT.formatted(id, currentVersion, expectedVersion));
  }

  public static ConflictException itemSetFull(final String id, final int limit) {
    return new ConflictException(
        AssessmentErrorCode.ITEM_SET_FULL, AssessmentMessages.ITEM_SET_FULL.formatted(id, limit));
  }

  public static TrellisException ownerRequired() {
    return new TrellisException(
        AssessmentErrorCode.ITEM_SET_OWNER_REQUIRED, AssessmentMessages.ITEM_SET_OWNER_REQUIRED);
  }
}
