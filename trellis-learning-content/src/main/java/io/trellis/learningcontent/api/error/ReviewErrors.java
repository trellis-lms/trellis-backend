package io.trellis.learningcontent.api.error;

import io.trellis.common.error.ConflictException;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.error.TrellisException;
import java.util.Map;

/** Exceptions of review, so every entry point reports the same code and wording. */
public final class ReviewErrors {
  private static final String VERSION_PROPERTY = "version";

  private ReviewErrors() {}

  public static NotFoundException cardNotFound(final String id) {
    return new NotFoundException(
        ReviewErrorCode.REVIEW_CARD_NOT_FOUND,
        LearningContentMessages.REVIEW_CARD_NOT_FOUND.formatted(id));
  }

  public static NotFoundException sourceNotFound(final String cardId, final String sourceId) {
    return new NotFoundException(
        ReviewErrorCode.REVIEW_SOURCE_NOT_FOUND,
        LearningContentMessages.REVIEW_SOURCE_NOT_FOUND.formatted(cardId, sourceId));
  }

  public static NotFoundException answerNotFound(final String clientReviewId) {
    return new NotFoundException(
        ReviewErrorCode.REVIEW_ANSWER_NOT_FOUND,
        LearningContentMessages.REVIEW_ANSWER_NOT_FOUND.formatted(clientReviewId));
  }

  /** {@code version} is the card's version now, so the screen can reload it. */
  public static TrellisException cardChanged(
      final long id, final long currentVersion, final long expectedVersion) {
    return new TrellisException(
        ReviewErrorCode.REVIEW_CARD_CHANGED,
        LearningContentMessages.REVIEW_CARD_CHANGED.formatted(id, currentVersion, expectedVersion),
        Map.of(VERSION_PROPERTY, String.valueOf(currentVersion)),
        null);
  }

  public static TrellisException cardSuspended(final long id, final long currentVersion) {
    return new TrellisException(
        ReviewErrorCode.REVIEW_CARD_CHANGED,
        LearningContentMessages.REVIEW_CARD_SUSPENDED.formatted(id),
        Map.of(VERSION_PROPERTY, String.valueOf(currentVersion)),
        null);
  }

  public static ConflictException answerIdReused(final String clientReviewId) {
    return new ConflictException(
        ReviewErrorCode.REVIEW_ANSWER_ID_REUSED,
        LearningContentMessages.REVIEW_ANSWER_ID_REUSED.formatted(clientReviewId));
  }

  public static ConflictException undoRefused(final String clientReviewId) {
    return new ConflictException(
        ReviewErrorCode.REVIEW_UNDO_REFUSED,
        LearningContentMessages.REVIEW_UNDO_REFUSED.formatted(clientReviewId));
  }

  public static ConflictException sentenceKept(final String cardId) {
    return new ConflictException(
        ReviewErrorCode.REVIEW_SENTENCE_KEPT,
        LearningContentMessages.REVIEW_SENTENCE_KEPT.formatted(cardId));
  }

  public static TrellisException cardVersionMismatch(
      final String id, final long currentVersion, final long expectedVersion) {
    return new TrellisException(
        ReviewErrorCode.REVIEW_CARD_VERSION_MISMATCH,
        LearningContentMessages.REVIEW_CARD_VERSION_CONFLICT.formatted(
            id, currentVersion, expectedVersion));
  }

  public static TrellisException settingsVersionMismatch(
      final long currentVersion, final long expectedVersion) {
    return new TrellisException(
        ReviewErrorCode.REVIEW_SETTINGS_VERSION_MISMATCH,
        LearningContentMessages.REVIEW_SETTINGS_VERSION_CONFLICT.formatted(
            currentVersion, expectedVersion));
  }
}
