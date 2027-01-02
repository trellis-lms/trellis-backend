package io.trellis.learningcontent.api.error;

import io.trellis.common.error.ConflictException;
import io.trellis.common.error.NotFoundException;
import io.trellis.common.error.TrellisException;
import io.trellis.common.error.ValidationException;
import io.trellis.common.validation.Violation;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Exceptions of the video feature, so every entry point reports the same code and wording. */
public final class VideoErrors {
  private static final String CURRENT_PROPERTY = "current";
  private static final String LANGUAGE_FIELD = "language";
  private static final String RESETS_AT_PROPERTY = "resetsAt";
  private static final String MAX_CHARACTERS_PROPERTY = "maxCharacters";
  private static final String INVALID = "INVALID";

  private VideoErrors() {}

  public static TrellisException learnerRequired() {
    return new TrellisException(
        VideoErrorCode.VIDEO_LEARNER_REQUIRED,
        "A signed-in user account is required for video study");
  }

  public static ValidationException languageFilterUnsupported() {
    return new ValidationException(
        List.of(
            new Violation(
                LANGUAGE_FIELD, INVALID, LearningContentMessages.LANGUAGE_CODE_UNSUPPORTED)));
  }

  public static NotFoundException publicVideoNotFound(final String videoId) {
    return new NotFoundException(
        VideoErrorCode.VIDEO_PUBLIC_NOT_FOUND, "Public video " + videoId + " not found");
  }

  public static ConflictException publicVideoSortRunning(final String videoId) {
    return new ConflictException(
        VideoErrorCode.VIDEO_PUBLIC_SORT_RUNNING, "Video " + videoId + " is still being sorted");
  }

  public static NotFoundException transcriptNotFound(final String id) {
    return new NotFoundException(
        VideoErrorCode.VIDEO_TRANSCRIPT_NOT_FOUND, "Video transcript " + id + " not found");
  }

  /** {@code where} says which sentence was asked for, without its text. */
  public static TrellisException practiceSentenceUnknown(final String where) {
    return new TrellisException(
        VideoErrorCode.PRACTICE_SENTENCE_UNKNOWN,
        LearningContentMessages.PRACTICE_SENTENCE_UNKNOWN.formatted(where));
  }

  public static TrellisException transcriptDailyLimit() {
    return new TrellisException(
        VideoErrorCode.VIDEO_TRANSCRIPT_DAILY_LIMIT,
        LearningContentMessages.VIDEO_TRANSCRIPT_DAILY_LIMIT);
  }

  /** {@code resetsAt} is when the day's count starts again. */
  public static TrellisException translationDailyLimit(final Instant resetsAt) {
    return new TrellisException(
        VideoErrorCode.VIDEO_TRANSLATION_DAILY_LIMIT,
        LearningContentMessages.VIDEO_TRANSLATION_DAILY_LIMIT,
        Map.of(RESETS_AT_PROPERTY, resetsAt.toString()),
        null);
  }

  public static TrellisException translationPlatformLimit(final Instant resetsAt) {
    return new TrellisException(
        VideoErrorCode.VIDEO_TRANSLATION_PLATFORM_LIMIT,
        LearningContentMessages.VIDEO_TRANSLATION_PLATFORM_LIMIT,
        Map.of(RESETS_AT_PROPERTY, resetsAt.toString()),
        null);
  }

  public static TrellisException translationServerOff() {
    return new TrellisException(
        VideoErrorCode.VIDEO_TRANSLATION_SERVER_OFF,
        LearningContentMessages.VIDEO_TRANSLATION_SERVER_OFF);
  }

  public static TrellisException wordMeaningUnavailable() {
    return new TrellisException(
        VideoErrorCode.VIDEO_WORD_MEANING_UNAVAILABLE,
        LearningContentMessages.VIDEO_WORD_MEANING_UNAVAILABLE);
  }

  public static TrellisException wordMeaningFailed() {
    return new TrellisException(
        VideoErrorCode.VIDEO_WORD_MEANING_FAILED,
        LearningContentMessages.VIDEO_WORD_MEANING_FAILED);
  }

  public static TrellisException translationSharingOff() {
    return new TrellisException(
        VideoErrorCode.VIDEO_TRANSLATION_SHARING_OFF,
        LearningContentMessages.VIDEO_TRANSLATION_SHARING_OFF);
  }

  public static TrellisException translationTooLong(final int maxCharacters) {
    return new TrellisException(
        VideoErrorCode.VIDEO_TRANSLATION_TOO_LONG,
        LearningContentMessages.VIDEO_TRANSLATION_TOO_LONG.formatted(maxCharacters),
        Map.of(MAX_CHARACTERS_PROPERTY, maxCharacters),
        null);
  }

  /** {@code current} is what is stored now, so the screen can offer to load it. */
  public static TrellisException translationProviderConflict(final Object current) {
    return new TrellisException(
        VideoErrorCode.TRANSLATION_PROVIDER_CONFLICT,
        LearningContentMessages.TRANSLATION_PROVIDER_CONFLICT,
        Map.of(CURRENT_PROPERTY, current),
        null);
  }

  public static NotFoundException translationKeyMissing(final String provider) {
    return new NotFoundException(
        VideoErrorCode.TRANSLATION_PROVIDER_KEY_MISSING,
        LearningContentMessages.TRANSLATION_PROVIDER_KEY_MISSING.formatted(provider));
  }

  public static NotFoundException translationNotFound(final String id, final String language) {
    return new NotFoundException(
        VideoErrorCode.VIDEO_TRANSLATION_NOT_FOUND,
        "No " + language + " translation of video transcript " + id);
  }

  public static NotFoundException translationRequestNotFound(
      final String id, final String language) {
    return new NotFoundException(
        VideoErrorCode.VIDEO_TRANSLATION_REQUEST_NOT_FOUND,
        "No " + language + " translation request for video transcript " + id);
  }

  public static NotFoundException readingsNotFound(final String id) {
    return new NotFoundException(
        VideoErrorCode.VIDEO_TRANSCRIPT_READINGS_NOT_FOUND,
        LearningContentMessages.VIDEO_TRANSCRIPT_READINGS_NOT_FOUND.formatted(id));
  }

  public static TrellisException readingsLanguageUnsupported(final String id) {
    return new TrellisException(
        VideoErrorCode.VIDEO_TRANSCRIPT_READINGS_LANGUAGE_UNSUPPORTED,
        LearningContentMessages.VIDEO_TRANSCRIPT_READINGS_LANGUAGE_UNSUPPORTED.formatted(id));
  }

  public static ConflictException transcriptNotReady(final String id) {
    return new ConflictException(
        VideoErrorCode.VIDEO_TRANSCRIPT_NOT_READY, "Video transcript " + id + " is not ready");
  }

  public static ConflictException transcriptResultStale(final String id) {
    return new ConflictException(
        VideoErrorCode.VIDEO_TRANSCRIPT_RESULT_STALE,
        LearningContentMessages.VIDEO_TRANSCRIPT_RESULT_STALE.formatted(id));
  }

  public static NotFoundException libraryEntryNotFound(final String videoId) {
    return new NotFoundException(
        VideoErrorCode.VIDEO_LIBRARY_ENTRY_NOT_FOUND,
        LearningContentMessages.VIDEO_LIBRARY_ENTRY_NOT_FOUND.formatted(videoId));
  }

  public static NotFoundException noteNotFound(final String id) {
    return new NotFoundException(
        VideoErrorCode.VIDEO_NOTE_NOT_FOUND,
        LearningContentMessages.VIDEO_NOTE_NOT_FOUND.formatted(id));
  }

  public static TrellisException noteVersionMismatch(
      final String id, final long currentVersion, final long expectedVersion) {
    return new TrellisException(
        VideoErrorCode.VIDEO_NOTE_VERSION_MISMATCH,
        LearningContentMessages.VIDEO_NOTE_VERSION_CONFLICT.formatted(
            id, currentVersion, expectedVersion));
  }

  /** {@code current} is what is stored now, so the screen can offer to load it. */
  public static TrellisException captionPolicyConflict(final Object current) {
    return new TrellisException(
        VideoErrorCode.CAPTION_POLICY_CONFLICT,
        LearningContentMessages.CAPTION_POLICY_CONFLICT,
        Map.of(CURRENT_PROPERTY, current),
        null);
  }

  public static NotFoundException reservationNotFound(final String key) {
    return new NotFoundException(
        VideoErrorCode.CAPTION_RESERVATION_NOT_FOUND,
        LearningContentMessages.CAPTION_RESERVATION_NOT_FOUND.formatted(key));
  }

  public static TrellisException reservationKeyReused(final String key) {
    return new TrellisException(
        VideoErrorCode.CAPTION_RESERVATION_KEY_REUSED,
        LearningContentMessages.CAPTION_RESERVATION_KEY_REUSED.formatted(key));
  }

  public static TrellisException unsupportedUsagePeriod() {
    return new TrellisException(
        VideoErrorCode.CAPTION_USAGE_PERIOD_UNSUPPORTED,
        LearningContentMessages.CAPTION_USAGE_PERIOD_UNSUPPORTED);
  }
}
