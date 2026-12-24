package io.trellis.assessment.api.error;

import io.trellis.common.error.ConflictException;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.error.TrellisException;
import io.trellis.common.error.ValidationException;
import io.trellis.common.validation.Violation;
import java.util.List;

/** Exceptions of the Assessment module, so every entry point reports the same code and wording. */
public final class AssessmentErrors {
  private AssessmentErrors() {}

  public static NotFoundException bankNotFound(final String id) {
    return new NotFoundException(
        AssessmentErrorCode.QUESTION_BANK_NOT_FOUND,
        AssessmentMessages.QUESTION_BANK_NOT_FOUND.formatted(id));
  }

  public static NotFoundException questionNotFound(final String id) {
    return new NotFoundException(
        AssessmentErrorCode.QUESTION_NOT_FOUND,
        AssessmentMessages.QUESTION_NOT_FOUND.formatted(id));
  }

  public static NotFoundException questionSetNotFound(final String id) {
    return new NotFoundException(
        AssessmentErrorCode.QUESTION_SET_NOT_FOUND,
        AssessmentMessages.QUESTION_SET_NOT_FOUND.formatted(id));
  }

  public static NotFoundException questionSetRevisionNotFound(final String id, final int number) {
    return new NotFoundException(
        AssessmentErrorCode.QUESTION_SET_REVISION_NOT_FOUND,
        AssessmentMessages.QUESTION_SET_REVISION_NOT_FOUND.formatted(number, id));
  }

  public static ValidationException nothingToCopy() {
    return new ValidationException(
        AssessmentErrorCode.QUESTION_SET_NOTHING_TO_COPY,
        List.of(
            new Violation(
                AssessmentMessages.Fields.QUESTION_REVISION_IDS,
                AssessmentViolationCodes.DUPLICATE,
                AssessmentMessages.NOTHING_TO_COPY)));
  }

  public static ValidationException tooManyPictures(final int count, final int max) {
    return new ValidationException(
        AssessmentErrorCode.EXAM_TOO_MANY_PICTURES,
        List.of(
            new Violation(
                AssessmentMessages.Fields.PICTURES,
                AssessmentViolationCodes.COUNT,
                AssessmentMessages.TOO_MANY_PICTURES.formatted(count, max))));
  }

  public static ConflictException bankArchived(final String id) {
    return new ConflictException(
        AssessmentErrorCode.QUESTION_BANK_ARCHIVED,
        AssessmentMessages.QUESTION_BANK_ARCHIVED.formatted(id));
  }

  public static TrellisException versionMismatch(
      final String id, final long currentVersion, final long expectedVersion) {
    return new TrellisException(
        AssessmentErrorCode.ASSESSMENT_VERSION_MISMATCH,
        AssessmentMessages.VERSION_CONFLICT.formatted(id, currentVersion, expectedVersion));
  }

  public static TrellisException ownerRequired() {
    return new TrellisException(
        AssessmentErrorCode.ASSESSMENT_OWNER_REQUIRED, AssessmentMessages.OWNER_REQUIRED);
  }
}
